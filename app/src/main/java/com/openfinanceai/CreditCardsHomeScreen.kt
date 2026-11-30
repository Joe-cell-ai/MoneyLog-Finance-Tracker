package com.openfinanceai

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.Telephony
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

internal data class CCAccount(val id:String,val bank:String,val nickname:String,val last4:String,val network:String)
internal data class CCStatement(val id:String,val cardId:String,val date:String,val due:String,val total:Long,val minimum:Long,val paid:Long)
internal data class CCPayment(val id:String,val statementId:String,val amount:Long,val date:String,val method:String,val source:String,val reference:String)
internal data class CCData(val cards:List<CCAccount>,val bills:List<CCStatement>,val payments:List<CCPayment>)
internal object CreditCardBills {
 private const val P="open_finance_data"
 private fun array(c:Context,k:String)=runCatching{JSONArray(c.getSharedPreferences(P,0).getString(k,"[]")?:"[]")}.getOrElse{JSONArray()}
 private fun migrateAmountsToPaise(c:Context){
  val prefs=c.getSharedPreferences(P,0)
  if(prefs.getBoolean("cc_amounts_are_paise",false))return
  val bills=array(c,"cc_bills_v2")
  for(i in 0 until bills.length()){
   val bill=bills.optJSONObject(i)?:continue
   listOf("total","minimum","paid").forEach{field->
    if(bill.has(field)){
     val value=bill.optLong(field)
     bill.put(field,if(value<=0L)value else value.coerceAtMost(Long.MAX_VALUE/100L)*100L)
    }
   }
  }
  val payments=array(c,"cc_payments_v2")
  for(i in 0 until payments.length()){
   val payment=payments.optJSONObject(i)?:continue
   if(payment.has("amount")){
    val value=payment.optLong("amount")
    payment.put("amount",if(value<=0L)value else value.coerceAtMost(Long.MAX_VALUE/100L)*100L)
   }
  }
  prefs.edit().putString("cc_bills_v2",bills.toString()).putString("cc_payments_v2",payments.toString())
   .putBoolean("cc_amounts_are_paise",true).apply()
 }
 fun read(c:Context):CCData {
  migrateAmountsToPaise(c)
  val a=array(c,"cc_cards_v2");val b=array(c,"cc_bills_v2");val p=array(c,"cc_payments_v2")
  val cards=(0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{j->CCAccount(j.optString("id"),j.optString("bank"),j.optString("nickname"),j.optString("last4"),j.optString("network"))}}
  val bills=(0 until b.length()).mapNotNull{b.optJSONObject(it)?.let{j->CCStatement(j.optString("id"),j.optString("cardId"),j.optString("date"),j.optString("due"),j.optLong("total"),j.optLong("minimum"),j.optLong("paid"))}}
  val pays=(0 until p.length()).mapNotNull{p.optJSONObject(it)?.let{j->CCPayment(j.optString("id"),j.optString("statementId"),j.optLong("amount"),j.optString("date"),j.optString("method"),j.optString("source"),j.optString("reference"))}}
  return CCData(cards,bills,pays)
 }
 private fun save(c:Context,d:CCData){
  val cards=JSONArray().apply{d.cards.forEach{put(JSONObject().put("id",it.id).put("bank",it.bank).put("nickname",it.nickname).put("last4",it.last4).put("network",it.network))}}
  val bills=JSONArray().apply{d.bills.forEach{put(JSONObject().put("id",it.id).put("cardId",it.cardId).put("date",it.date).put("due",it.due).put("total",it.total).put("minimum",it.minimum).put("paid",it.paid))}}
  val pays=JSONArray().apply{d.payments.forEach{put(JSONObject().put("id",it.id).put("statementId",it.statementId).put("amount",it.amount).put("date",it.date).put("method",it.method).put("source",it.source).put("reference",it.reference))}}
  c.getSharedPreferences(P,0).edit().putString("cc_cards_v2",cards.toString()).putString("cc_bills_v2",bills.toString()).putString("cc_payments_v2",pays.toString()).putBoolean("cc_amounts_are_paise",true).apply()
 }
 fun addCard(c:Context,bank:String,nick:String,last4:String,network:String){val d=read(c);if(d.cards.any{it.bank.equals(bank,true)&&it.last4==last4})return;save(c,d.copy(cards=d.cards+CCAccount(UUID.randomUUID().toString(),bank,nick,last4,network)))}
 fun addBill(c:Context,card:String,date:String,due:String,total:Long,min:Long):Boolean{
  if(runCatching{LocalDate.parse(date);LocalDate.parse(due)}.isFailure||total<=0||min<0||min>total)return false
  val d=read(c)
  val existing=d.bills.firstOrNull{it.cardId==card&&it.due==due}
  if(existing!=null){
   if(existing.total==total&&existing.minimum==min)return false
   val updated=d.bills.map{if(it.id==existing.id)it.copy(date=date,total=total,minimum=min,paid=existing.paid.coerceAtMost(total))else it}
   save(c,d.copy(bills=updated));CreditCardReminderScheduler.schedule(c);return true
  }
  save(c,d.copy(bills=d.bills+CCStatement(UUID.randomUUID().toString(),card,date,due,total,min,0)))
  CreditCardReminderScheduler.schedule(c);return true
 }
 fun addPayment(c:Context,billId:String,amount:Long,date:String,method:String,source:String,ref:String):Boolean{
  if(amount<=0||runCatching{LocalDate.parse(date)}.isFailure)return false
  val d=read(c);val bill=d.bills.firstOrNull{it.id==billId}?:return false
  if(amount>bill.total-bill.paid)return false
  if(source=="SMS"&&d.payments.any{it.source=="SMS"&&(if(ref.isNotBlank())it.reference==ref else it.statementId==billId&&it.amount==amount&&it.date==date)})return false
  save(c,d.copy(bills=d.bills.map{if(it.id==billId)it.copy(paid=it.paid+amount)else it},payments=d.payments+CCPayment(UUID.randomUUID().toString(),billId,amount,date,method,source,ref)));return true
 }
 fun scanInbox(c:Context):Int {
  if(c.checkSelfPermission(android.Manifest.permission.READ_SMS)!=PackageManager.PERMISSION_GRANTED)return -1
  var count=0
  c.contentResolver.query(Telephony.Sms.CONTENT_URI,arrayOf("_id",Telephony.Sms.BODY,Telephony.Sms.DATE,Telephony.Sms.ADDRESS),null,null,Telephony.Sms.DATE+" DESC")?.use{cursor->
   val idIndex=cursor.getColumnIndexOrThrow("_id")
   val bodyIndex=cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
   val dateIndex=cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
   val addressIndex=cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
   var scanned=0
   while(cursor.moveToNext()&&scanned<1000){
    scanned++
    val body=cursor.getString(bodyIndex).orEmpty()
    val key=cursor.getString(addressIndex).orEmpty().trim()+"|"+cursor.getLong(dateIndex)+"|"+body.hashCode()
    if(ingestSms(c,body,key))count++
   }
  }
  return count
 }
 fun ingestSms(c:Context,body:String,messageKey:String=""):Boolean{
  val d=read(c)
  val statement=CreditCardSmsParser.parseStatement(body)
  if(statement!=null){
   val exact=d.cards.firstOrNull{it.last4==statement.last4&&it.bank.equals(statement.bankName,true)}
   val unique=d.cards.filter{it.last4==statement.last4}.singleOrNull()
   val card=exact?:unique?:(if(statement.bankName.isNotBlank()){
    addCard(c,statement.bankName,"Credit Card",statement.last4,"Unknown")
    read(c).cards.firstOrNull{it.last4==statement.last4&&it.bank.equals(statement.bankName,true)}
   }else null)?:return false
   return addBill(c,card.id,LocalDate.now().toString(),statement.dueDate,statement.totalPaise,statement.minimumPaise)
  }
  val payment=CreditCardSmsParser.parsePayment(body)?:return false
  val card=d.cards.firstOrNull{it.last4==payment.last4}?:return false
  val open=d.bills.filter{it.cardId==card.id&&it.total>it.paid}
  if(open.size!=1)return false
  return addPayment(c,open[0].id,payment.amountPaise,LocalDate.now().toString(),"Bank SMS","SMS",messageKey)
 }
}
internal fun ccFormat(paise:Long):String = NumberFormat.getCurrencyInstance(Locale("en","IN")).apply {
 minimumFractionDigits=2
 maximumFractionDigits=2
}.format(java.math.BigDecimal.valueOf(paise,2))
internal fun ccParseAmountPaise(raw:String):Long? = runCatching {
 java.math.BigDecimal(raw.trim().replace(",","")).movePointRight(2).longValueExact()
}.getOrNull()
@Composable
fun CreditCardsHomeScreen(onBack:()->Unit){
 val ctx=LocalContext.current
 var data by remember{mutableStateOf(CreditCardBills.read(ctx))}
 var page by remember{mutableIntStateOf(0)}
 var addCard by remember{mutableStateOf(false)}
 var billFor by remember{mutableStateOf<CCAccount?>(null)}
 var payFor by remember{mutableStateOf<CCStatement?>(null)}
 var bank by remember{mutableStateOf("")};var nick by remember{mutableStateOf("")};var last by remember{mutableStateOf("")};var network by remember{mutableStateOf("Visa")}
 var total by remember{mutableStateOf("")};var minimum by remember{mutableStateOf("")};var due by remember{mutableStateOf(LocalDate.now().plusDays(20).toString())}
 var amount by remember{mutableStateOf("")};var method by remember{mutableStateOf("UPI")};var reference by remember{mutableStateOf("")}
 var smsMessage by remember{mutableStateOf("")}
 val smsPermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(granted){val n=CreditCardBills.scanInbox(ctx);smsMessage=if(n>=0)"Imported "+n+" credit-card message(s)." else "SMS scan unavailable.";data=CreditCardBills.read(ctx)}else smsMessage="SMS permission was not granted."}
 val reminderPrefs=remember{ctx.getSharedPreferences("open_finance_data",Context.MODE_PRIVATE)}
 var r7 by remember{mutableStateOf(reminderPrefs.getBoolean("cc_reminder_7",true))}
 var r3 by remember{mutableStateOf(reminderPrefs.getBoolean("cc_reminder_3",true))}
 var r1 by remember{mutableStateOf(reminderPrefs.getBoolean("cc_reminder_1",true))}
 fun refresh(){data=CreditCardBills.read(ctx)}
 DisposableEffect(ctx){val r=object:BroadcastReceiver(){override fun onReceive(c:Context?,i:Intent?){refresh()}};ContextCompat.registerReceiver(ctx,r,IntentFilter(SmsAutoImportReceiver.ACTION_IMPORTED),ContextCompat.RECEIVER_NOT_EXPORTED);onDispose{runCatching{ctx.unregisterReceiver(r)}}}
 val outstanding=data.bills.sumOf{(it.total-it.paid).coerceAtLeast(0)}
 Column(Modifier.fillMaxSize().padding(horizontal=16.dp, vertical=10.dp)){
  Row(verticalAlignment=Alignment.CenterVertically){
   IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Back")}
   Column(Modifier.weight(1f)){Text("Credit Cards",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Text("Bills, payments & due dates",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
   TextButton(onClick={addCard=true}){Text("+ Add card")}
  }
  val monthStart=LocalDate.now().withDayOfMonth(1).toString()
  val paidThisMonth=data.payments.filter{it.date>=monthStart}.sumOf{it.amount}
  val outstanding=data.bills.sumOf{(it.total-it.paid).coerceAtLeast(0)}
  val dueSoon=data.bills.filter{it.total>it.paid}.sortedBy{it.due}
  Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)){
   Column(Modifier.padding(18.dp)){
    Text("TOTAL OUTSTANDING",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onPrimaryContainer)
    Text(ccFormat(outstanding),fontSize=30.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer)
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
     Column{Text("Paid this month",fontSize=12.sp,color=MaterialTheme.colorScheme.onPrimaryContainer);Text(ccFormat(paidThisMonth),fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onPrimaryContainer)}
     Column(horizontalAlignment=Alignment.End){Text("Bills to pay",fontSize=12.sp,color=MaterialTheme.colorScheme.onPrimaryContainer);Text(dueSoon.size.toString(),fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onPrimaryContainer)}
    }
   }
  }
  Spacer(Modifier.height(12.dp))
  Row(verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f)){Text("SMS statement sync",fontWeight=FontWeight.SemiBold);Text("Read bill and payment alerts from your bank",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
   TextButton(onClick={smsPermission.launch(android.Manifest.permission.READ_SMS)}){Text("Scan SMS")}
  }
  if(smsMessage.isNotBlank())Text(smsMessage,fontSize=12.sp,color=MaterialTheme.colorScheme.primary)
  Text("BILLS TO PAY",style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=8.dp,bottom=6.dp))
  if(dueSoon.isEmpty())Text("No unpaid statements found. New statements will appear here when detected from SMS.",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(vertical=8.dp))
  LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(9.dp)){
   items(dueSoon.take(5),key={it.id}){bill->
    val card=data.cards.firstOrNull{it.id==bill.cardId}
    val remaining=(bill.total-bill.paid).coerceAtLeast(0)
    val days=runCatching{java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(),LocalDate.parse(bill.due))}.getOrNull()
    Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp)){
     Column(Modifier.padding(14.dp)){
      Row(verticalAlignment=Alignment.CenterVertically){
       Column(Modifier.weight(1f)){Text((card?.bank?:"Credit Card")+" ···· "+(card?.last4?:""),fontWeight=FontWeight.Bold);Text("Due "+bill.due,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
       Text(if(days!=null&&days<0)"OVERDUE" else if(days==0L)"DUE TODAY" else "UPCOMING",fontSize=10.sp,fontWeight=FontWeight.Bold,color=if(days!=null&&days<=3)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
      }
      Spacer(Modifier.height(8.dp))
      Text(ccFormat(remaining),fontSize=23.sp,fontWeight=FontWeight.Bold)
      Text("Statement "+ccFormat(bill.total)+"  ·  Paid "+ccFormat(bill.paid)+"  ·  Minimum "+ccFormat(bill.minimum),fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement=Arrangement.End,modifier=Modifier.fillMaxWidth()){
       TextButton(onClick={payFor=bill}){Text("Record payment")}
       TextButton(onClick={billFor=card}){Text("Update statement")}
      }
     }
    }
   }
   item{
    Text("MY CARDS",style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=8.dp,bottom=2.dp))
   }
   items(data.cards,key={it.id}){card->
    val latest=data.bills.filter{it.cardId==card.id}.maxByOrNull{it.due}
    Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp)){
     Column(Modifier.padding(14.dp)){
      Row(verticalAlignment=Alignment.CenterVertically){
       Icon(Icons.Default.CreditCard,null,tint=MaterialTheme.colorScheme.primary)
       Spacer(Modifier.width(10.dp))
       Column(Modifier.weight(1f)){Text(card.bank,fontWeight=FontWeight.Bold);Text(card.nickname+" · •••• "+card.last4,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
       Text(card.network,fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if(latest!=null){
       Divider(Modifier.padding(vertical=8.dp))
       Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        Column{Text("Statement amount",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(ccFormat(latest.total),fontWeight=FontWeight.SemiBold)}
        Column(horizontalAlignment=Alignment.End){Text("Still outstanding",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(ccFormat((latest.total-latest.paid).coerceAtLeast(0)),fontWeight=FontWeight.Bold)}
       }
       Text("Due "+latest.due+" · Paid "+ccFormat(latest.paid)+" · Minimum "+ccFormat(latest.minimum),fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=5.dp))
      }else Text("No statement detected yet",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=8.dp))
     }
    }
   }
   item{
    Text("RECENT PAYMENTS",style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=10.dp,bottom=4.dp))
    if(data.payments.isEmpty())Text("Confirmed card payments will appear here.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
   }
   items(data.payments.sortedByDescending{it.date}.take(8),key={it.id}){payment->
    val bill=data.bills.firstOrNull{it.id==payment.statementId}
    val card=bill?.let{b->data.cards.firstOrNull{it.id==b.cardId}}
    Row(Modifier.fillMaxWidth().padding(vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
     Column(Modifier.weight(1f)){Text((card?.bank?:"Credit Card")+" · "+payment.date,fontWeight=FontWeight.Medium);Text(payment.method+" · "+payment.source,fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
     Text("-"+ccFormat(payment.amount),fontWeight=FontWeight.SemiBold)
    }
   }
   item{
    Text("REMINDERS",style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=10.dp,bottom=4.dp))
    listOf("7 days before" to r7,"3 days before" to r3,"1 day before" to r1).forEachIndexed{i,p->
     Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
      Checkbox(p.second,{v->when(i){0->r7=v;1->r3=v;else->r1=v}})
      Text(p.first,fontSize=13.sp)
     }
    }
    Button(onClick={ctx.getSharedPreferences("open_finance_data",0).edit().putBoolean("cc_reminder_7",r7).putBoolean("cc_reminder_3",r3).putBoolean("cc_reminder_1",r1).apply();CreditCardReminderScheduler.schedule(ctx)},modifier=Modifier.fillMaxWidth()){Text("Save reminder settings")}
   }
  }
 }
 if(addCard)AlertDialog(onDismissRequest={addCard=false},title={Text("Add credit card")},text={Column{OutlinedTextField(bank,{bank=it},label={Text("Bank name")});OutlinedTextField(nick,{nick=it},label={Text("Nickname")});OutlinedTextField(last,{last=it.filter(Char::isDigit).take(4)},label={Text("Last four digits")});OutlinedTextField(network,{network=it},label={Text("Network")});Text("Never enter full card number, CVV or PIN.",fontSize=11.sp)}},confirmButton={TextButton(onClick={if(bank.isNotBlank()&&last.length==4){CreditCardBills.addCard(ctx,bank,nick.ifBlank{"Credit Card"},last,network);addCard=false;refresh();bank="";nick="";last=""}}){Text("Save")}},dismissButton={TextButton(onClick={addCard=false}){Text("Cancel")}})
 billFor?.let{c->AlertDialog(onDismissRequest={billFor=null},title={Text("Add statement")},text={Column{OutlinedTextField(total,{total=it},label={Text("Total amount due ₹")});OutlinedTextField(minimum,{minimum=it},label={Text("Minimum amount due ₹")});OutlinedTextField(due,{due=it},label={Text("Due date YYYY-MM-DD")})}},confirmButton={TextButton(onClick={if(CreditCardBills.addBill(ctx,c.id,LocalDate.now().toString(),due,ccParseAmountPaise(total)?:0,ccParseAmountPaise(minimum)?:ccParseAmountPaise(total)?:0)){billFor=null;refresh();total="";minimum=""}}){Text("Save statement")}},dismissButton={TextButton(onClick={billFor=null}){Text("Cancel")}})}
 payFor?.let{b->AlertDialog(onDismissRequest={payFor=null},title={Text("Record payment")},text={Column{Text("Remaining "+ccFormat(b.total-b.paid));OutlinedTextField(amount,{amount=it},label={Text("Amount ₹")});OutlinedTextField(method,{method=it},label={Text("Method: UPI / Net Banking / Card / Manual")});OutlinedTextField(reference,{reference=it},label={Text("Reference (optional)")})}},confirmButton={TextButton(onClick={if(CreditCardBills.addPayment(ctx,b.id,ccParseAmountPaise(amount)?:0,LocalDate.now().toString(),method,"Manual",reference)){payFor=null;refresh();amount="";reference=""}}){Text("Save payment")}},dismissButton={TextButton(onClick={payFor=null}){Text("Cancel")}})}
}
