package com.worklog.pro

import android.app.*
import android.content.*
import android.graphics.Typeface
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextDirectionHeuristics
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity() {
    data class Entry(val id: Long, val date: String, val type: String, val note: String = "", val minutes: Int = 0, val amount: Double = 0.0, val checkIn: String? = null, val checkOut: String? = null)
    private val prefs by lazy { getSharedPreferences("worklog", MODE_PRIVATE) }
    private val secureStore by lazy { EncryptedWorkLogStore(prefs) }
    private var secureStorageReady = true
    private val entries = mutableListOf<Entry>()
    private val types = listOf("حضور وانصراف", "نص يوم", "نص يوم سنوي", "نص يوم بدون مرتب", "نسيان بصمة", "إذن ساعة", "إجازة", "إجازة سنوية", "إجازة بدون مرتب", "تبديل إجازة", "غياب", "تأخير", "إضافي", "مكافأة", "خصم يدوي")
    private val activeTypes = listOf("حضور وانصراف", "نص يوم", "نسيان بصمة", "إذن ساعة", "إجازة", "إجازة سنوية", "إجازة بدون مرتب", "تبديل إجازة", "غياب", "تأخير", "إضافي")
    private val bg=0xFF080D18.toInt(); private val card=0xFF111B2A.toInt()
    private val cyan=0xFF22D3EE.toInt(); private val green=0xFF34D399.toInt()
    private val purple=0xFF818CF8.toInt(); private val red=0xFFFB7185.toInt()
    private val white=0xFFF8FAFC.toInt(); private val muted=0xFF94A3B8.toInt()
    private var salary=0.0; private var annualLeave=21; private var workDays=26; private var hoursPerDay=8
    private var month=monthKey(); private var filter="الكل"; private var csv=""; private var backupJson=""
    private lateinit var root: LinearLayout; private lateinit var list: LinearLayout
    private lateinit var summary: TextView; private lateinit var monthText: TextView

    private var relockOnResume = false
    private var localDataWarning = false
    private var localDataWarningShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        load()
        if (!secureStorageReady) {
            showSecureRecoveryScreen()
            return
        }
        if (prefs.getString("pin_hash", null).isNullOrBlank()) ui() else showPinUnlock()
    }

    override fun onStop() {
        super.onStop()
        if (!prefs.getString("pin_hash", null).isNullOrBlank()) {
            relockOnResume = true
        }
    }

    override fun onStart() {
        super.onStart()
        if (relockOnResume && !prefs.getString("pin_hash", null).isNullOrBlank()) {
            relockOnResume = false
            showPinUnlock()
        }
    }

    private fun ui() {
        val scroll=ScrollView(this).apply { setBackgroundColor(bg) }
        root=LinearLayout(this).apply { orientation=1; layoutDirection=View.LAYOUT_DIRECTION_RTL; setPadding(dp(17),dp(22),dp(17),dp(30)) }
        scroll.addView(root); setContentView(scroll)
        if(localDataWarning && !localDataWarningShown) {
            localDataWarningShown=true
            Toast.makeText(this,"بعض البيانات المحلية غير سليمة ولم يتم تحميل السجلات. لا تمسح بيانات التطبيق؛ استعد نسخة احتياطية إن وجدت.",Toast.LENGTH_LONG).show()
        }
        val head=LinearLayout(this).apply { orientation=0; gravity=Gravity.CENTER_VERTICAL; layoutDirection=View.LAYOUT_DIRECTION_RTL }
        val labels=LinearLayout(this).apply { orientation=1 }
        labels.addView(t("WORKLOG PRO",22,cyan,true)); labels.addView(t("إدارة الحضور والوقت والراتب",13,muted))
        head.addView(labels,LinearLayout.LayoutParams(0,-2,1f))
        head.addView(actionButton("الإعدادات",0xFF1E293B.toInt()) { settings() })
        root.addView(head)
        root.addView(panel().apply {
            addView(t("لوحة التحكم • ${today()}",14,muted))
            val row=LinearLayout(this@MainActivity).apply { orientation=0; layoutDirection=View.LAYOUT_DIRECTION_RTL }
            row.addView(metric("حركات الشهر", monthEntries().size.toString(),cyan),weight())
            row.addView(metric("إجازات مستخدمة","%.1f".format(Locale.US,usedLeave()),purple),weight())
            row.addView(metric("رصيد متبقٍ","%.1f".format(Locale.US,balance()),green),weight())
            addView(row)
            val records=monthEntries()
            val attendance=AttendanceSummaryCalculator.summarize(
                records.filter { it.type=="حضور وانصراف" }.map { it.date to it.minutes }
            )
            val late=records.filter { it.type=="تأخير" }.sumOf { it.minutes }
            val permission=records.filter { it.type=="إذن ساعة" }.sumOf { it.minutes }
            val overtime=records.filter { it.type=="إضافي" }.sumOf { it.minutes }
                        val dayDeductions=AttendanceDeductionCalculator.calculate(records.map { it.date to it.type },month.substring(0,4))
            val net=try {
                PayrollCalculator.calculate(PayrollInput(salary,workDays,hoursPerDay,late,permission,overtime,0.0,0.0,dayDeductions.unpaidLeaveDays,dayDeductions.absenceDays,dayDeductions.halfDays,dayDeductions.unpaidHalfLeaveDays)).netExpected
            } catch(_:Exception) { 0.0 }
            val stats=LinearLayout(this@MainActivity).apply { orientation=0; layoutDirection=View.LAYOUT_DIRECTION_RTL }
            stats.addView(metric("أيام الحضور",attendance.attendanceDays.toString(),green),weight())
            stats.addView(metric("ساعات العمل","%.1f".format(Locale.US,attendance.totalMinutes/60.0),cyan),weight())
            stats.addView(metric("صافي متوقع","%.0f ج.م".format(Locale.US,net),purple),weight())
            addView(stats)
        }.also { marginTop(it,dp(16)) })
        root.addView(t("تسجيل حركة جديدة",18,white,true).apply { setPadding(0,dp(20),0,dp(10)) })
        activeTypes.filterNot { it=="إجازة سنوية" || it=="إجازة بدون مرتب" }.chunked(3).forEach { chunk ->
            val row=LinearLayout(this).apply { orientation=0; layoutDirection=View.LAYOUT_DIRECTION_RTL }
            chunk.forEach { type ->
                row.addView(actionButton(type,when(type) {
                    "إجازة"->0xFF14532D.toInt(); "تبديل إجازة"->0xFF312E81.toInt()
                    "تأخير"->0xFF7F1D1D.toInt(); else->0xFF164E63.toInt()
                }) { when(type) { "إجازة" -> chooseLeaveType(); "نص يوم" -> chooseHalfDayType(); else -> add(type) } },
                    LinearLayout.LayoutParams(0,dp(54),1f).apply { setMargins(dp(3),dp(3),dp(3),dp(3)) })
            }
            root.addView(row)
        }
        root.addView(t("ملخص الشهر",18,white,true).apply { setPadding(0,dp(20),0,dp(8)) })
        val toolsRow=LinearLayout(this).apply { orientation=0; layoutDirection=View.LAYOUT_DIRECTION_RTL }
        toolsRow.addView(actionButton("تفاصيل المرتب",0xFF164E63.toInt()) { payroll() },LinearLayout.LayoutParams(0,dp(48),1f))
        toolsRow.addView(actionButton("التقرير السنوي",0xFF312E81.toInt()) { annualReport() },LinearLayout.LayoutParams(0,dp(48),1f))
        root.addView(toolsRow)
        summary=t("",13,white); root.addView(panel().apply { addView(summary) })
        val monthRow=LinearLayout(this).apply { orientation=0; gravity=Gravity.CENTER_VERTICAL; layoutDirection=View.LAYOUT_DIRECTION_RTL }
        monthText=t(monthTitle(),16,white,true); monthRow.addView(monthText,LinearLayout.LayoutParams(0,-2,1f))
        monthRow.addView(Button(this).apply { text="‹"; setOnClickListener { shift(-1) } })
        monthRow.addView(Button(this).apply { text="›"; setOnClickListener { shift(1) } })
        root.addView(monthRow.apply { setPadding(0,dp(20),0,dp(5)) })
        root.addView(actionButton("عرض التقويم الشهري",0xFF1E293B.toInt()) { calendarDialog() })
        val spinner=Spinner(this); val opts=listOf("الكل")+activeTypes+listOf("نص يوم سنوي","نص يوم بدون مرتب")
        spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,opts)
        spinner.onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(p:AdapterView<*>?) {}
            override fun onItemSelected(p:AdapterView<*>?,v:View?,pos:Int,id:Long) { filter=opts[pos]; render() }
        }
        root.addView(spinner)
        list=LinearLayout(this).apply { orientation=1 }; root.addView(list)
        root.addView(actionButton("تصدير التقارير",0xFF1E293B.toInt()) { exportMenu() })
        root.addView(actionButton("النسخ الاحتياطي والاستعادة",0xFF1E293B.toInt()) { backupMenu() })
        root.addView(actionButton("سجل التعديلات والحذف",0xFF1E293B.toInt()) { showAuditLog() })
        root.addView(t("يتم حفظ بياناتك على الهاتف دون إنترنت.",12,muted).apply { setPadding(0,dp(12),0,0) })
        refresh()
    }

    private fun chooseHalfDayType() {
        AlertDialog.Builder(this).setTitle("اختر نوع نصف اليوم")
            .setItems(arrayOf("نصف يوم من الإجازة السنوية", "نصف يوم بدون مرتب")) { _, which ->
                add(if(which==0) "نص يوم سنوي" else "نص يوم بدون مرتب")
            }.setNegativeButton("إلغاء",null).show()
    }

    private fun chooseLeaveType() {
        AlertDialog.Builder(this).setTitle("اختر نوع الإجازة")
            .setItems(arrayOf("إجازة سنوية", "إجازة بدون مرتب")) { _, which ->
                add(if(which==0) "إجازة سنوية" else "إجازة بدون مرتب")
            }.setNegativeButton("إلغاء",null).show()
    }

    private fun add(type:String) {
        val box=LinearLayout(this).apply { orientation=1; setPadding(dp(18),dp(8),dp(18),0) }
        val note=EditText(this).apply { hint="ملاحظة اختيارية"; setTextColor(white); setHintTextColor(muted) }
        val mins=EditText(this).apply { hint="المدة بالدقائق"; setTextColor(white); setHintTextColor(muted); inputType=android.text.InputType.TYPE_CLASS_NUMBER }
        val amount=EditText(this).apply { hint="المبلغ بالجنيه"; setTextColor(white); setHintTextColor(muted); inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL }
        var checkIn:String?=null
        var checkOut:String?=null
        val timeButtons=LinearLayout(this).apply { orientation=1 }
        if(type=="حضور وانصراف") {
            val inButton=Button(this).apply { text="اختيار وقت الحضور"; isAllCaps=false }
            val outButton=Button(this).apply { text="اختيار وقت الانصراف"; isAllCaps=false }
            inButton.setOnClickListener {
                val now=Calendar.getInstance()
                TimePickerDialog(this@MainActivity,{ _,hour,minute ->
                    checkIn=String.format(Locale.US,"%02d:%02d",hour,minute)
                    inButton.text="الحضور: $checkIn"
                },now.get(Calendar.HOUR_OF_DAY),now.get(Calendar.MINUTE),true).show()
            }
            outButton.setOnClickListener {
                val now=Calendar.getInstance()
                TimePickerDialog(this@MainActivity,{ _,hour,minute ->
                    checkOut=String.format(Locale.US,"%02d:%02d",hour,minute)
                    outButton.text="الانصراف: $checkOut"
                },now.get(Calendar.HOUR_OF_DAY),now.get(Calendar.MINUTE),true).show()
            }
            timeButtons.addView(inButton); timeButtons.addView(outButton)
        }
        var chosenDate=today()
        val dateButton=Button(this).apply { text="التاريخ: $chosenDate"; isAllCaps=false; setOnClickListener {
            val p=chosenDate.split("-")
            DatePickerDialog(this@MainActivity,{ _,y,m,d ->
                chosenDate=String.format(Locale.US,"%04d-%02d-%02d",y,m+1,d); text="التاريخ: $chosenDate"
            },p[0].toInt(),p[1].toInt()-1,p[2].toInt()).show()
        } }
        box.addView(dateButton)
        if(type=="حضور وانصراف") box.addView(timeButtons)
        box.addView(note)
        if(type=="تأخير" || type=="إذن ساعة" || type=="إضافي") box.addView(mins)
        
        AlertDialog.Builder(this).setTitle("تسجيل $type").setView(box)
            .setPositiveButton("حفظ") { _,_ ->
                val minutes=mins.text.toString().toIntOrNull()?.coerceAtLeast(0)?:0
                val value=amount.text.toString().toDoubleOrNull()?.coerceAtLeast(0.0)?:0.0
                val attendanceMinutes = if(type=="حضور وانصراف") {
                    if(checkIn==null || checkOut==null) {
                        Toast.makeText(this,"اختار وقت الحضور والانصراف أولًا",Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                    durationMinutes(checkIn!!,checkOut!!) ?: run {
                        Toast.makeText(this,"وقت الحضور والانصراف لازم يكونوا مختلفين",Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                } else minutes
                val created = Entry(EntryIdGenerator.next(System.currentTimeMillis(), entries.map { it.id }),chosenDate,type,note.text.toString().trim(),attendanceMinutes,value,checkIn,checkOut)
                entries.add(0,created)
                logAudit("إضافة", created)
                save(); refresh(); Toast.makeText(this,"تم التسجيل",0).show()
            }.setNegativeButton("إلغاء",null).show()
    }
    private fun refresh() {
        if (!::summary.isInitialized) return
        monthText.text=monthTitle()
        summary.text=activeTypes.joinToString("     •     ") { "$it: ${monthEntries().count { e->e.type==it }}" } +
            "\nالمرتب الشهري: ${"%.2f".format(Locale.US,salary)} ج.م  |  أيام العمل: $workDays"
        render()
    }

    private fun render() {
        if (!::list.isInitialized) return
        list.removeAllViews()
        val shown=entries.filter { it.date.startsWith(month) && (filter=="الكل" || it.type==filter) }.sortedByDescending { it.id }
        if(shown.isEmpty()) { list.addView(panel().apply { addView(t("لا توجد تسجيلات في هذا الشهر.",13,muted)) }); return }
        shown.forEach { e ->
            val row=LinearLayout(this).apply { orientation=0; gravity=Gravity.CENTER_VERTICAL; layoutDirection=View.LAYOUT_DIRECTION_RTL }
            val info=LinearLayout(this).apply { orientation=1 }
            info.addView(t(e.type,15,white,true))
            info.addView(t(e.date+
                (if(e.checkIn!=null) " • حضور ${e.checkIn}" else "")+
                (if(e.checkOut!=null) " • انصراف ${e.checkOut}" else "")+
                (if(e.minutes>0) " • ${if(e.type=="حضور وانصراف") "مدة العمل" else "المدة"} ${e.minutes} دقيقة" else "")+
                (if(e.amount>0) " • ${"%.2f".format(Locale.US,e.amount)} ج.م" else "")+
                (if(e.note.isNotBlank()) " • "+e.note else ""),12,muted))
            row.addView(info,LinearLayout.LayoutParams(0,-2,1f))
            row.addView(TextView(this).apply { text="⋮"; textSize=24f; setTextColor(cyan); setPadding(dp(12),0,dp(5),0); setOnClickListener { menu(e) } })
            list.addView(panel().apply { addView(row) },LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(6) })
        }
    }

    private fun menu(e:Entry) {
        val actions=mutableListOf("تعديل النوع","تعديل التاريخ","تعديل الملاحظة","تعديل المدة أو المبلغ")
        if(e.type=="حضور وانصراف") actions.add("تعديل وقت الحضور والانصراف")
        actions.add("حذف")
        AlertDialog.Builder(this).setTitle("إدارة التسجيل").setItems(actions.toTypedArray()) { _,n ->
            when(actions[n]) {
                "تعديل النوع" -> AlertDialog.Builder(this).setItems((activeTypes+listOf("نص يوم سنوي","نص يوم بدون مرتب")).toTypedArray()) { _,i -> replace(e,e.copy(type=(activeTypes+listOf("نص يوم سنوي","نص يوم بدون مرتب"))[i])) }.show()
                "تعديل التاريخ" -> { val p=e.date.split("-"); DatePickerDialog(this,{ _,y,m,d -> replace(e,e.copy(date=String.format(Locale.US,"%04d-%02d-%02d",y,m+1,d))) },p[0].toInt(),p[1].toInt()-1,p[2].toInt()).show() }
                "تعديل الملاحظة" -> { val input=EditText(this).apply { setText(e.note); setTextColor(white) }; AlertDialog.Builder(this).setTitle("الملاحظة").setView(input).setPositiveButton("حفظ"){_,_->replace(e,e.copy(note=input.text.toString()))}.setNegativeButton("إلغاء",null).show() }
                "تعديل المدة أو المبلغ" -> {
                    val box=LinearLayout(this).apply { orientation=1; setPadding(dp(16),0,dp(16),0) }
                    val mins=input("المدة بالدقائق",e.minutes.toString())
                    val amount=input("المبلغ بالجنيه",e.amount.toString())
                    box.addView(mins); box.addView(amount)
                    AlertDialog.Builder(this).setTitle("تعديل القيم").setView(box)
                        .setPositiveButton("حفظ"){_,_->
                            val mm=mins.text.toString().toIntOrNull()
                            val aa=amount.text.toString().toDoubleOrNull()
                            if(mm==null || mm<0 || aa==null || aa<0) Toast.makeText(this,"أدخل أرقامًا صحيحة غير سالبة",Toast.LENGTH_LONG).show()
                            else replace(e,e.copy(minutes=mm,amount=aa))
                        }.setNegativeButton("إلغاء",null).show()
                }
                "تعديل وقت الحضور والانصراف" -> editAttendanceTimes(e)
                "حذف" -> AlertDialog.Builder(this).setMessage("حذف التسجيل؟").setPositiveButton("حذف"){_,_->
                    entries.removeAll{it.id==e.id}
                    logAudit("حذف", e)
                    save();refresh()
                }.setNegativeButton("إلغاء",null).show()
            }
        }.setNegativeButton("إلغاء",null).show()
    }

    private fun editAttendanceTimes(e:Entry) {
        fun parts(value:String?):Pair<Int,Int> {
            val p=value?.split(":")
            val h=p?.getOrNull(0)?.toIntOrNull()?.coerceIn(0,23) ?: 9
            val m=p?.getOrNull(1)?.toIntOrNull()?.coerceIn(0,59) ?: 0
            return h to m
        }
        val start=parts(e.checkIn)
        TimePickerDialog(this,{ _,sh,sm ->
            val end=parts(e.checkOut)
            TimePickerDialog(this,{ _,eh,em ->
                val inTime=String.format(Locale.US,"%02d:%02d",sh,sm)
                val outTime=String.format(Locale.US,"%02d:%02d",eh,em)
                val duration=durationMinutes(inTime,outTime)
                if(duration==null) Toast.makeText(this,"وقت الحضور والانصراف لازم يكونوا مختلفين",Toast.LENGTH_LONG).show()
                else replace(e,e.copy(checkIn=inTime,checkOut=outTime,minutes=duration))
            },end.first,end.second,true).show()
        },start.first,start.second,true).show()
    }
    private fun replace(old:Entry,new:Entry) {
        val i=entries.indexOfFirst{it.id==old.id}
        if(i>=0) {
            entries[i]=new
            logAudit("تعديل", new, "قبل: " + old.type + " • بعد: " + new.type)
        }
        save();refresh()
    }

    private fun logAudit(action:String, entry:Entry, extra:String="") {
        try {
            val logs=JSONArray(secureStore.getString("audit_log","[]"))
            logs.put(JSONObject().apply {
                put("at",System.currentTimeMillis())
                put("action",action)
                put("date",entry.date)
                put("type",entry.type)
                put("id",entry.id)
                put("extra",if(extra.isBlank()) entry.note else extra)
            })
            val bounded=JSONArray()
            val start=(logs.length()-300).coerceAtLeast(0)
            for(i in start until logs.length()) bounded.put(logs.getJSONObject(i))
            if (!secureStore.putString("audit_log",bounded.toString())) throw IllegalStateException("تعذر حفظ سجل التعديلات المشفر")
        } catch (_:Exception) { }
    }

    private fun logSettingsAudit(before:String, after:String) {
        try {
            val logs=JSONArray(secureStore.getString("audit_log","[]"))
            logs.put(JSONObject().apply {
                put("at",System.currentTimeMillis())
                put("action","تعديل إعدادات")
                put("date",SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date()))
                put("type","إعدادات العمل")
                put("id",0)
                put("extra","قبل: $before\nبعد: $after")
            })
            val bounded=JSONArray()
            val start=(logs.length()-300).coerceAtLeast(0)
            for(i in start until logs.length()) bounded.put(logs.getJSONObject(i))
            if (!secureStore.putString("audit_log",bounded.toString())) throw IllegalStateException("تعذر حفظ سجل التعديلات المشفر")
        } catch (_:Exception) { }
    }
    private fun showAuditLog() {
        val logs=try { JSONArray(secureStore.getString("audit_log","[]")) } catch (_:Exception) { JSONArray() }
        if(logs.length()==0) {
            AlertDialog.Builder(this).setTitle("سجل التعديلات").setMessage("لا توجد تعديلات أو عمليات مسجلة حتى الآن.")
                .setPositiveButton("إغلاق",null).show()
            return
        }
        val formatter=SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.getDefault())
        val lines=(logs.length()-1 downTo 0).joinToString("\n\n") { i ->
            val item=logs.getJSONObject(i)
            val whenText=formatter.format(Date(item.optLong("at")))
            whenText + "\n" + item.optString("action") + " • " + item.optString("type") + " • " + item.optString("date") +
                (item.optString("extra").takeIf { it.isNotBlank() }?.let { "\n" + it } ?: "")
        }
        AlertDialog.Builder(this).setTitle("سجل التعديلات • آخر " + logs.length() + " عملية")
            .setMessage(lines).setPositiveButton("إغلاق",null).show()
    }

    private fun settings() {
        fun settingsSnapshot() = "المرتب=${salary} ج.م، أيام العمل=$workDays، رصيد الإجازة=$annualLeave يوم، ساعات العمل=$hoursPerDay ساعة"
        val previousSettings=settingsSnapshot()
        val box=LinearLayout(this).apply {
            orientation=1
            setPadding(dp(20),0,dp(20),0)
        }
        val s=input("المرتب الشهري بالجنيه",if(salary>0)salary.toString() else "")
        val w=input("أيام العمل في الشهر",workDays.toString())
        val l=input("رصيد الإجازة السنوي بالأيام",annualLeave.toString())
        val h=input("ساعات العمل اليومية",hoursPerDay.toString())
        box.addView(s);box.addView(w);box.addView(l);box.addView(h)
        box.addView(Button(this).apply {
            text = if (prefs.getString("pin_hash", null).isNullOrBlank()) "تفعيل قفل التطبيق برقم سري" else "إدارة قفل التطبيق"
            isAllCaps = false
            setOnClickListener { pinSettings() }
        })
        val dialog=AlertDialog.Builder(this)
            .setTitle("إعدادات العمل")
            .setView(box)
            .setPositiveButton("حفظ",null)
            .setNegativeButton("إلغاء",null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val parsedSalary=s.text.toString().trim().toDoubleOrNull()
                val parsedDays=w.text.toString().trim().toIntOrNull()
                val parsedLeave=l.text.toString().trim().toIntOrNull()
                val parsedHours=h.text.toString().trim().toIntOrNull()
                when {
                    parsedSalary==null || !parsedSalary.isFinite() || parsedSalary<0.0 -> s.error="أدخل مرتبًا صحيحًا أكبر من أو يساوي صفر"
                    parsedDays==null || parsedDays !in 1..31 -> w.error="أيام العمل يجب أن تكون من 1 إلى 31"
                    parsedLeave==null || parsedLeave !in 0..365 -> l.error="رصيد الإجازة يجب أن يكون من 0 إلى 365"
                    parsedHours==null || parsedHours !in 1..24 -> h.error="ساعات العمل يجب أن تكون من 1 إلى 24"
                    else -> {
                        val saved = secureStore.putAll(mapOf(
                            "salary" to parsedSalary.toString(),
                            "days" to parsedDays,
                            "leave" to parsedLeave,
                            "hours_per_day" to parsedHours
                        ))
                        if (!saved) {
                            Toast.makeText(this,"تعذر حفظ الإعدادات المشفرة. لم يتم اعتماد التغييرات.",Toast.LENGTH_LONG).show()
                            return@setOnClickListener
                        }
                        salary=parsedSalary
                        workDays=parsedDays
                        annualLeave=parsedLeave
                        hoursPerDay=parsedHours
                        val updatedSettings=settingsSnapshot()
                        if(previousSettings!=updatedSettings) logSettingsAudit(previousSettings,updatedSettings)
                        refresh()
                        dialog.dismiss()
                        Toast.makeText(this,"تم حفظ إعدادات العمل",Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        dialog.show()
    }
    private fun pinSettings() {
        val enabled = !prefs.getString("pin_hash", null).isNullOrBlank()
        val options = if (enabled) arrayOf("تغيير الرقم السري", "إلغاء قفل التطبيق") else arrayOf("تفعيل قفل التطبيق")
        AlertDialog.Builder(this).setTitle("حماية التطبيق")
            .setItems(options) { _, which ->
                if (!enabled || which == 0) setupPin()
                else AlertDialog.Builder(this).setTitle("إلغاء القفل")
                    .setMessage("هل تريد إلغاء طلب الرقم السري عند فتح التطبيق؟")
                    .setPositiveButton("إلغاء القفل") { _, _ ->
                        prefs.edit().remove("pin_hash").remove("pin_salt").remove("pin_failed_attempts").remove("pin_lock_until").apply()
                        Toast.makeText(this, "تم إلغاء قفل التطبيق", Toast.LENGTH_SHORT).show()
                    }.setNegativeButton("رجوع", null).show()
            }.setNegativeButton("إغلاق", null).show()
    }

    private fun setupPin() {
        val pin = EditText(this).apply {
            hint = "رقم سري من 4 إلى 8 أرقام"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setTextColor(white); setHintTextColor(muted)
        }
        AlertDialog.Builder(this).setTitle("إنشاء رقم سري").setMessage("احفظ الرقم السري جيدًا، وصدّر نسخة احتياطية JSON قبل التفعيل. لا توجد طريقة لاستعادة الرقم إذا نسيته.")
            .setView(pin).setPositiveButton("التالي") { _, _ ->
                val value = pin.text.toString()
                if (!value.matches(Regex("\\d{4,8}"))) {
                    Toast.makeText(this, "الرقم السري يجب أن يكون من 4 إلى 8 أرقام", Toast.LENGTH_LONG).show()
                } else {
                    val confirm = EditText(this).apply {
                        hint = "أعد إدخال الرقم السري"
                        inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
                        setTextColor(white); setHintTextColor(muted)
                    }
                    AlertDialog.Builder(this).setTitle("تأكيد الرقم السري").setView(confirm)
                        .setPositiveButton("حفظ") { _, _ ->
                            if (confirm.text.toString() != value) {
                                Toast.makeText(this, "الرقمان غير متطابقين", Toast.LENGTH_LONG).show()
                            } else {
                                val salt = PinSecurity.newSalt()
                                val hash = PinSecurity.hash(value, salt)
                                prefs.edit().putString("pin_salt", salt).putString("pin_hash", hash).remove("pin_failed_attempts").remove("pin_lock_until").apply()
                                Toast.makeText(this, "تم تفعيل قفل التطبيق", Toast.LENGTH_LONG).show()
                            }
                        }.setNegativeButton("إلغاء", null).show()
                }
            }.setNegativeButton("إلغاء", null).show()
    }

    private fun showPinUnlock() {
        val pin = EditText(this).apply {
            hint = "أدخل الرقم السري"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setTextColor(white); setHintTextColor(muted)
        }
        val dialog = AlertDialog.Builder(this).setTitle("سجل الشغل Pro")
            .setMessage("التطبيق محمي برقم سري")
            .setView(pin).setCancelable(false)
            .setPositiveButton("فتح", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val now = System.currentTimeMillis()
                val lockUntil = prefs.getLong("pin_lock_until", 0L)
                val remaining = PinAttemptPolicy.remainingMillis(lockUntil, now)
                if (remaining > 0L) {
                    pin.text.clear()
                    pin.error = "التطبيق مقفول مؤقتًا. حاول بعد ${(remaining + 999L) / 1000L} ثانية"
                    return@setOnClickListener
                }
                val salt = prefs.getString("pin_salt", "").orEmpty()
                val expected = prefs.getString("pin_hash", "").orEmpty()
                if (PinSecurity.verify(pin.text.toString(), salt, expected)) {
                    prefs.edit().remove("pin_failed_attempts").remove("pin_lock_until").apply()
                    dialog.dismiss()
                    ui()
                } else {
                    val attempts = prefs.getInt("pin_failed_attempts", 0) + 1
                    val duration = PinAttemptPolicy.lockDurationMillis(attempts)
                    val editor = prefs.edit().putInt("pin_failed_attempts", attempts)
                    if (duration > 0L) {
                        editor.putLong("pin_lock_until", now + duration)
                    }
                    editor.apply()
                    pin.text.clear()
                    pin.error = if (duration > 0L) {
                        "محاولات كثيرة. تم قفل التطبيق مؤقتًا لمدة ${duration / 1000L} ثانية"
                    } else {
                        "الرقم السري غير صحيح"
                    }
                }
            }
        }
        dialog.show()
        dialog.setCanceledOnTouchOutside(false)
    }

    private fun input(h:String,v:String)=EditText(this).apply { hint=h;setText(v);setTextColor(white);setHintTextColor(muted);inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL }

    private fun exportMenu() {
        AlertDialog.Builder(this).setTitle("اختر نوع التقرير")
            .setItems(arrayOf("تصدير كل السجلات CSV", "تقرير الشهر الحالي CSV", "تقرير الشهر الحالي PDF", "تصدير سجل التعديلات CSV")) { _, which ->
                when(which) {
                    0 -> export()
                    1 -> exportMonthlyReport()
                    2 -> exportMonthlyPdf()
                    else -> exportAuditLog()
                }
            }.setNegativeButton("إلغاء",null).show()
    }

    private fun exportAuditLog() {
        val logs=try { JSONArray(secureStore.getString("audit_log","[]")) } catch (_:Exception) { JSONArray() }
        if(logs.length()==0) {
            Toast.makeText(this,"لا يوجد سجل تعديلات لتصديره",Toast.LENGTH_LONG).show()
            return
        }
        csv=buildString {
            append("التاريخ والوقت,العملية,نوع الحركة,تاريخ الحركة,رقم الحركة,تفاصيل")
            append(10.toChar())
            val formatter=SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US)
            val quote=34.toChar().toString()
            for(i in 0 until logs.length()) {
                val item=logs.getJSONObject(i)
                val fields=listOf(
                    formatter.format(Date(item.optLong("at"))),
                    item.optString("action"),
                    item.optString("type"),
                    item.optString("date"),
                    item.optString("id"),
                    item.optString("extra")
                )
                append(fields.joinToString(",") { CsvFieldEncoder.encode(it) })
                append(10.toChar())
            }
        }
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type="text/csv"
            putExtra(Intent.EXTRA_TITLE,"WorkLogPro_Audit_Log.csv")
        },93)
    }

    private fun exportMonthlyReport() {
        val records=monthEntries().sortedBy { it.date }
        if(records.isEmpty()) { Toast.makeText(this,"لا توجد بيانات في الشهر المحدد",Toast.LENGTH_LONG).show(); return }
        val late=records.filter { it.type=="تأخير" }.sumOf { it.minutes }
        val permission=records.filter { it.type=="إذن ساعة" }.sumOf { it.minutes }
        val overtime=records.filter { it.type=="إضافي" }.sumOf { it.minutes }
                val dayDeductions=AttendanceDeductionCalculator.calculate(records.map { it.date to it.type },month.substring(0,4))
        val unpaidDays=dayDeductions.unpaidLeaveDays
        val absentDays=dayDeductions.absenceDays
        val halfDays=dayDeductions.halfDays
        val result=try { PayrollCalculator.calculate(PayrollInput(salary,workDays,hoursPerDay,late,permission,overtime,0.0,0.0,unpaidDays,absentDays,halfDays,dayDeductions.unpaidHalfLeaveDays)) } catch(_:Exception) { null }
        csv=buildString {
            append("تقرير WorkLog Pro الشهري,${monthTitle()}\n")
            append("المرتب الأساسي,${salary}\nأيام العمل الشهرية,${workDays}\n")
            append("أيام الإجازة السنوية,${LeaveBalanceCalculator.usedLeaveUnits(records.map { it.date to it.type },month.substring(0,4))}\n")
            append("أيام الإجازة بدون مرتب,${unpaidDays}\n")
            append("أيام الغياب,${absentDays}\n")
            append("أنصاف الأيام بدون مرتب,${dayDeductions.unpaidHalfLeaveDays}\nأيام نصف يوم أخرى,${halfDays}\n")
            if(result!=null) {
                append("قيمة اليوم,${result.dailyRate}\nخصم التأخير,${result.lateDeduction}\nخصم الأذونات,${result.permissionDeduction}\n")
                append("قيمة الإضافي,${result.overtimePay}\nخصم الإجازة بدون مرتب,${result.unpaidLeaveDeduction}\nخصم نصف يوم بدون مرتب,${result.unpaidHalfLeaveDeduction}\n")
                append("خصم الغياب,${result.absenceDeduction}\n")
                append("خصم نصف يوم,${result.halfDayDeduction}\n")
                append("إجمالي الخصومات,${result.totalDeductions}\nصافي المرتب المتوقع,${result.netExpected}\n")
            }
            append("\nالتاريخ,نوع الحركة,وقت الحضور,وقت الانصراف,المدة بالدقائق,المبلغ,ملاحظات\n")
            records.forEach { e ->
                val fields=listOf(e.date,e.type,e.checkIn.orEmpty(),e.checkOut.orEmpty(),e.minutes.toString(),e.amount.toString(),e.note)
                append(fields.map { CsvFieldEncoder.encode(it) }.joinToString(","))
                append(10.toChar())
            }
        }
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type="text/csv"; putExtra(Intent.EXTRA_TITLE,"تقرير_${month}.csv") },91)
    }
    private fun exportMonthlyPdf() {
        if(monthEntries().isEmpty()) { Toast.makeText(this,"لا توجد بيانات في الشهر المحدد",Toast.LENGTH_LONG).show(); return }
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type="application/pdf"
            putExtra(Intent.EXTRA_TITLE,"تقرير_${month}.pdf")
        },92)
    }

    private fun writeMonthlyPdf(uri:android.net.Uri) {
        val records=monthEntries().sortedBy { it.date }
        val year=month.substring(0,4)
        val late=records.filter { it.type=="تأخير" }.sumOf { it.minutes }
        val permission=records.filter { it.type=="إذن ساعة" }.sumOf { it.minutes }
        val overtime=records.filter { it.type=="إضافي" }.sumOf { it.minutes }
                val dayDeductions=AttendanceDeductionCalculator.calculate(records.map { it.date to it.type },year)
        val unpaid=dayDeductions.unpaidLeaveDays
        val absent=dayDeductions.absenceDays
        val halfDays=dayDeductions.halfDays
        val payroll=try { PayrollCalculator.calculate(PayrollInput(salary,workDays,hoursPerDay,late,permission,overtime,0.0,0.0,unpaid,absent,halfDays,dayDeductions.unpaidHalfLeaveDays)) } catch(_:Exception) { null }
        val pdf=PdfDocument()
        val pageWidth=595; val pageHeight=842; val margin=42f; val contentWidth=pageWidth-(margin*2).toInt()
        val paint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.rgb(25,38,58); textSize=11f; typeface=Typeface.create("sans-serif",Typeface.NORMAL) }
        val titlePaint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.rgb(10,25,45); textSize=20f; typeface=Typeface.create("sans-serif",Typeface.BOLD) }
        val accent=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.rgb(0,150,180); strokeWidth=2f }
        var pageNumber=0
        var page:PdfDocument.Page?=null
        var canvas:android.graphics.Canvas?=null
        var y=0f
        fun startPage() {
            pageNumber++
            page=pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth,pageHeight,pageNumber).create())
            canvas=page!!.canvas
            canvas!!.drawColor(android.graphics.Color.WHITE)
            y=margin
            val header=StaticLayout.Builder.obtain("WorkLog Pro",0,"WorkLog Pro".length,titlePaint,contentWidth).setAlignment(Layout.Alignment.ALIGN_OPPOSITE).setTextDirection(TextDirectionHeuristics.RTL).setIncludePad(false).build()
            canvas!!.save(); canvas!!.translate(margin,y); header.draw(canvas!!); canvas!!.restore()
            y+=header.height+8f
            canvas!!.drawLine(margin,y,pageWidth-margin,y,accent); y+=20f
        }
        fun finishPage() { if(page!=null) { val footer=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.GRAY; textSize=9f }; canvas!!.drawText("WorkLog Pro  •  $pageNumber",pageWidth-margin-100,y.coerceAtMost(pageHeight-24f),footer); pdf.finishPage(page!!); page=null; canvas=null } }
        fun line(value:String, bold:Boolean=false, gap:Float=7f) {
            val p=if(bold) titlePaint else paint
            val layout=StaticLayout.Builder.obtain(value,0,value.length,p,contentWidth).setAlignment(Layout.Alignment.ALIGN_OPPOSITE).setTextDirection(TextDirectionHeuristics.RTL).setIncludePad(false).setLineSpacing(2f,1f).build()
            if(y+layout.height+gap>pageHeight-55f) { finishPage(); startPage() }
            canvas!!.save(); canvas!!.translate(margin,y); layout.draw(canvas!!); canvas!!.restore()
            y+=layout.height+gap
        }
        try {
            startPage()
            line("التقرير الشهري • ${monthTitle()}",true,14f)
            line("الملخص المالي",true,8f)
            line("المرتب الأساسي: ${"%.2f".format(Locale.US,salary)} ج.م")
            line("أيام العمل: $workDays  |  ساعات العمل اليومية: $hoursPerDay")
            line("الإجازة السنوية المستخدمة: ${LeaveBalanceCalculator.usedLeaveUnits(records.map { it.date to it.type },year)} يوم")
            line("الإجازة بدون مرتب: $unpaid يوم")
            line("أيام الغياب المسجلة: $absent يوم")
            line("أنصاف الأيام بدون مرتب: ${dayDeductions.unpaidHalfLeaveDays} يوم")
            line("أنصاف الأيام الأخرى: $halfDays يوم")
            if(payroll!=null) {
                line("قيمة اليوم: ${payroll.dailyRate} ج.م  |  قيمة الساعة: ${payroll.hourlyRate} ج.م")
                line("خصم التأخير: ${payroll.lateDeduction} ج.م  |  خصم الأذونات: ${payroll.permissionDeduction} ج.م")
                line("الإضافي: ${payroll.overtimePay} ج.م")
                line("خصم الإجازة بدون مرتب: ${payroll.unpaidLeaveDeduction} ج.م")
                line("خصم نصف يوم بدون مرتب: ${payroll.unpaidHalfLeaveDeduction} ج.م")
                line("خصم نصف يوم بدون مرتب: ${payroll.unpaidHalfLeaveDeduction} ج.م")
                line("خصم الغياب: ${payroll.absenceDeduction} ج.م")
                line("خصم نصف يوم: ${payroll.halfDayDeduction} ج.م")
                line("إجمالي الخصومات: ${payroll.totalDeductions} ج.م")
                line("صافي المرتب المتوقع: ${payroll.netExpected} ج.م",true,16f)
            }
            line("تفاصيل الحركات",true,8f)
            records.forEach { e ->
                val details=buildString {
                    append("${e.date}  •  ${e.type}")
                    if(e.checkIn!=null) append("  •  حضور ${e.checkIn}")
                    if(e.checkOut!=null) append("  •  انصراف ${e.checkOut}")
                    if(e.minutes>0) append("  •  ${e.minutes} دقيقة")
                    if(e.amount>0) append("  •  ${"%.2f".format(Locale.US,e.amount)} ج.م")
                    if(e.note.isNotBlank()) append("  •  ${e.note}")
                }
                line(details)
            }
            finishPage()
            contentResolver.openOutputStream(uri)?.use { pdf.writeTo(it) } ?: throw IllegalStateException("تعذر فتح الملف")
            Toast.makeText(this,"تم حفظ تقرير PDF بنجاح",Toast.LENGTH_LONG).show()
        } catch(e:Exception) {
            Toast.makeText(this,"تعذر إنشاء PDF: ${e.message ?: "خطأ غير معروف"}",Toast.LENGTH_LONG).show()
        } finally { if(page!=null) finishPage(); pdf.close() }
    }

    private fun export() {
        if(entries.isEmpty()){Toast.makeText(this,"لا توجد بيانات",0).show();return}
        csv = buildString {
            append("التاريخ,نوع الحركة,وقت الحضور,وقت الانصراف,المدة بالدقائق,المبلغ,ملاحظات\n")
            entries.sortedBy { it.date }.forEach { e ->
                val fields=listOf(e.date,e.type,e.checkIn.orEmpty(),e.checkOut.orEmpty(),e.minutes.toString(),e.amount.toString(),e.note)
                append(fields.map { CsvFieldEncoder.encode(it) }.joinToString(","))
                append(10.toChar())
            }
        }
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE);type="text/csv";putExtra(Intent.EXTRA_TITLE,"سجل_الشغل.csv") },88)
    }

    private fun backupMenu() {
        AlertDialog.Builder(this).setTitle("النسخ الاحتياطي")
            .setItems(arrayOf("إنشاء نسخة عادية (JSON)", "إنشاء نسخة مشفرة بكلمة مرور", "استعادة نسخة احتياطية")) { _,which ->
                when(which) {
                    0 -> createBackup(null)
                    1 -> requestEncryptedBackupPassword()
                    else -> chooseBackup()
                }
            }.setNegativeButton("إلغاء",null).show()
    }

    private fun requestEncryptedBackupPassword() {
        val box=LinearLayout(this).apply { orientation=1; setPadding(dp(18),dp(8),dp(18),0) }
        val password=EditText(this).apply {
            hint="كلمة مرور النسخة (8 أحرف على الأقل)"
            inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(white); setHintTextColor(muted)
        }
        val confirm=EditText(this).apply {
            hint="تأكيد كلمة المرور"
            inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(white); setHintTextColor(muted)
        }
        box.addView(password); box.addView(confirm)
        val dialog=AlertDialog.Builder(this).setTitle("تشفير النسخة الاحتياطية").setView(box)
            .setMessage("احتفظ بكلمة المرور في مكان آمن. لا يمكن استعادة النسخة المشفرة بدونها.")
            .setPositiveButton("إنشاء",null).setNegativeButton("إلغاء",null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val first=password.text.toString()
                when {
                    first.length !in 8..1024 -> password.error="استخدم كلمة مرور من 8 إلى 1024 حرفًا"
                    first!=confirm.text.toString() -> confirm.error="كلمتا المرور غير متطابقتين"
                    else -> {
                        dialog.dismiss()
                        createBackup(first)
                    }
                }
            }
        }
        dialog.show()
    }

    private fun buildBackupJson():String {
        val rootJson=JSONObject()
        rootJson.put("format","WorkLogProBackup")
        rootJson.put("version",1)
        rootJson.put("createdAt",System.currentTimeMillis())
        rootJson.put("salary",salary); rootJson.put("workDays",workDays)
        rootJson.put("annualLeave",annualLeave); rootJson.put("hoursPerDay",hoursPerDay)
        val array=JSONArray()
        entries.forEach { e ->
            array.put(JSONObject().apply {
                put("id",e.id); put("date",e.date); put("type",e.type)
                put("note",e.note); put("minutes",e.minutes); put("amount",e.amount)
                if(e.checkIn!=null) put("checkIn",e.checkIn)
                if(e.checkOut!=null) put("checkOut",e.checkOut)
            })
        }
        rootJson.put("entries",array)
        rootJson.put("auditLog",JSONArray(secureStore.getString("audit_log","[]")))
        return rootJson.toString(2)
    }

    private fun createBackup(password:String?) {
        try {
            val plain=buildBackupJson()
            backupJson=if(password==null) plain else BackupEncryption.encrypt(plain,password)
            val encrypted=password!=null
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type=if(encrypted) "application/octet-stream" else "application/json"
                putExtra(Intent.EXTRA_TITLE,if(encrypted) "WorkLogPro_Backup_Encrypted.wlp" else "WorkLogPro_Backup.json")
            },if(encrypted) 94 else 89)
        } catch(_:Exception) {
            Toast.makeText(this,"تعذر تجهيز النسخة الاحتياطية",Toast.LENGTH_LONG).show()
        }
    }

    private fun showSecureRecoveryScreen() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(24), dp(32), dp(24), dp(32))
            setBackgroundColor(bg)
        }
        panel.addView(TextView(this).apply {
            text = "تعذر فتح البيانات المحمية"
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(white)
            gravity = Gravity.CENTER
        })
        panel.addView(TextView(this).apply {
            text = "مفتاح التشفير المحلي غير متاح أو أن البيانات المشفرة لا يمكن قراءتها. بياناتك القديمة لم يتم استبدالها تلقائيًا. يمكنك استعادة نسخة JSON أو نسخة مشفرة سبق حفظها. لن يتم استبدال البيانات الحالية إلا بعد التحقق من ملف النسخة وتأكيدك."
            textSize = 15f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(24))
        })
        panel.addView(Button(this).apply {
            text = "اختيار نسخة احتياطية للاستعادة"
            isAllCaps = false
            setOnClickListener { chooseBackup() }
        })
        panel.addView(Button(this).apply {
            text = "إغلاق التطبيق"
            isAllCaps = false
            setOnClickListener { finish() }
        })
        setContentView(panel)
    }

    private fun chooseBackup() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type="*/*"
        },90)
    }

    private fun requestBackupDecryption(encryptedText:String) {
        val password=EditText(this).apply {
            hint="كلمة مرور النسخة الاحتياطية"
            inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(white); setHintTextColor(muted)
        }
        AlertDialog.Builder(this).setTitle("فك تشفير النسخة")
            .setMessage("أدخل كلمة المرور التي استخدمتها عند إنشاء النسخة.")
            .setView(password)
            .setPositiveButton("استعادة") { _,_ ->
                try {
                    val json=BackupEncryption.decrypt(encryptedText,password.text.toString())
                    restoreBackup(json)
                } catch(_:Exception) {
                    Toast.makeText(this,"كلمة المرور غير صحيحة أو الملف تالف",Toast.LENGTH_LONG).show()
                }
            }.setNegativeButton("إلغاء",null).show()
    }

    private fun restoreBackupFile(content:String) {
        if(BackupEncryption.isEncrypted(content)) requestBackupDecryption(content)
        else restoreBackup(content)
    }

    private fun restoreBackup(jsonText:String) {
        try {
            val obj=JSONObject(jsonText)
            if(obj.optString("format")!="WorkLogProBackup") throw IllegalArgumentException("ملف النسخة غير معروف")
            val backupVersion=obj.optInt("version",1)
            if(backupVersion !in 1..1) throw IllegalArgumentException("إصدار نسخة غير مدعوم")
            val array=obj.getJSONArray("entries")
            if(array.length()>100_000) throw IllegalArgumentException("حجم النسخة أكبر من المسموح")
            val restored=mutableListOf<Entry>()
            val restoredIds=HashSet<Long>()
            val dateFormat=SimpleDateFormat("yyyy-MM-dd",Locale.US).apply { isLenient=false }
            val timePattern=Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")
            for(i in 0 until array.length()) {
                val item=array.getJSONObject(i)
                val date=item.getString("date")
                val type=item.getString("type")
                val parsedDate=dateFormat.parse(date)
                if(parsedDate==null || dateFormat.format(parsedDate)!=date || type !in types) {
                    throw IllegalArgumentException("سجل غير صالح")
                }
                val id=item.optLong("id",System.currentTimeMillis()+i)
                val minutes=item.optInt("minutes",0)
                val amount=item.optDouble("amount",0.0)
                if(id<=0 || !restoredIds.add(id) || minutes<0 || amount.isNaN() || amount.isInfinite() || amount<0.0) {
                    throw IllegalArgumentException("قيم أو أرقام سجلات غير صالحة")
                }
                val checkIn=item.optString("checkIn").takeIf { it.isNotBlank() }
                val checkOut=item.optString("checkOut").takeIf { it.isNotBlank() }
                if((checkIn==null)!=(checkOut==null)) throw IllegalArgumentException("أوقات حضور غير مكتملة")
                if(checkIn!=null) {
                    val endTime=checkOut ?: throw IllegalArgumentException("وقت الانصراف غير موجود")
                    if(!timePattern.matches(checkIn) || !timePattern.matches(endTime)) {
                        throw IllegalArgumentException("تنسيق وقت غير صالح")
                    }
                    val calculated=durationMinutes(checkIn,endTime)
                    if(calculated==null || calculated!=minutes) throw IllegalArgumentException("مدة حضور غير متطابقة")
                }
                restored.add(Entry(id,date,type,item.optString("note",""),minutes,amount,checkIn,checkOut))
            }
            val restoredSalary=obj.optDouble("salary",salary)
            val restoredDays=obj.optInt("workDays",workDays)
            val restoredLeave=obj.optInt("annualLeave",annualLeave)
            val restoredHours=obj.optInt("hoursPerDay",hoursPerDay)
            if(restoredSalary.isNaN() || restoredSalary.isInfinite() || restoredSalary<0.0 ||
                restoredDays !in 1..31 || restoredLeave !in 0..365 || restoredHours !in 1..24) {
                throw IllegalArgumentException("إعدادات النسخة غير صالحة")
            }
            AlertDialog.Builder(this).setTitle("تأكيد الاستعادة")
                .setMessage("سيتم استبدال السجلات الحالية بعدد ${restored.size} سجل بالإصدار الموجود في النسخة الاحتياطية. هل تريد المتابعة؟")
                .setPositiveButton("استعادة") { _,_ ->
                    try {
                        val restoredAudit=obj.optJSONArray("auditLog") ?: JSONArray()
                        val safeAudit=JSONArray()
                        for(i in maxOf(0,restoredAudit.length()-300) until restoredAudit.length()) {
                            val item=restoredAudit.optJSONObject(i) ?: continue
                            safeAudit.put(item)
                        }
                        if (!secureStorageReady && !secureStore.initializeForRecovery()) {
                            throw IllegalStateException("تعذر تجهيز استعادة البيانات")
                        }
                        val committed=secureStore.putAll(mapOf(
                            "entries" to serializeEntries(restored),
                            "audit_log" to safeAudit.toString(),
                            "salary" to restoredSalary.toString(),
                            "days" to restoredDays,
                            "leave" to restoredLeave,
                            "hours_per_day" to restoredHours
                        ))
                        if(!committed) throw IllegalStateException("تعذر حفظ النسخة المشفرة")
                        secureStorageReady = true
                        entries.clear(); entries.addAll(restored)
                        salary=restoredSalary; workDays=restoredDays
                        annualLeave=restoredLeave; hoursPerDay=restoredHours
                        logAudit("استعادة نسخة احتياطية", restored.firstOrNull() ?: Entry(System.currentTimeMillis(),today(),"استعادة"), "عدد السجلات: " + restored.size)
                        if (::root.isInitialized) refresh() else {
                            if (prefs.getString("pin_hash", null).isNullOrBlank()) ui() else showPinUnlock()
                        }
                        Toast.makeText(this,"تمت استعادة النسخة الاحتياطية",Toast.LENGTH_LONG).show()
                    } catch(_:Exception) {
                        Toast.makeText(this,"فشلت الاستعادة؛ بياناتك الحالية لم تتغير",Toast.LENGTH_LONG).show()
                    }
                }.setNegativeButton("إلغاء",null).show()
        } catch(e:Exception) {
            Toast.makeText(this,"ملف النسخة الاحتياطية غير صالح أو تالف؛ لم يتم تغيير بياناتك",Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Document picker")
    override fun onActivityResult(req:Int,res:Int,data:Intent?){
        super.onActivityResult(req,res,data)
        if(res!=RESULT_OK) return
        val uri=data?.data?:return
        when(req) {
            92 -> writeMonthlyPdf(uri)
            88, 91, 93 -> try {
                contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write("\uFEFF"); it.write(csv) }
                Toast.makeText(this,"تم حفظ الملف",Toast.LENGTH_LONG).show()
            } catch(_:Exception) { Toast.makeText(this,"تعذر الحفظ",Toast.LENGTH_LONG).show() }
            89, 94 -> try {
                contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(backupJson) }
                Toast.makeText(this,if(req==94) "تم إنشاء نسخة مشفرة" else "تم إنشاء النسخة الاحتياطية",Toast.LENGTH_LONG).show()
            } catch(_:Exception) { Toast.makeText(this,"تعذر إنشاء النسخة",Toast.LENGTH_LONG).show() }
            90 -> try {
                val content=contentResolver.openInputStream(uri)?.use { BackupFileReader.readUtf8(it) } ?: throw IllegalArgumentException("ملف النسخة فارغ")
                restoreBackupFile(content)
            } catch(_:Exception) { Toast.makeText(this,"تعذر قراءة ملف النسخة",Toast.LENGTH_LONG).show() }
        }
    }


    private fun calendarDialog() {
        val wrap=LinearLayout(this).apply { orientation=1; setPadding(dp(12),dp(8),dp(12),dp(8)) }
        val grid=GridLayout(this).apply { columnCount=7; rowCount=7 }
        listOf("أحد","إثن","ثلا","أرب","خمي","جمع","سبت").forEach { day ->
            grid.addView(TextView(this).apply { text=day; gravity=Gravity.CENTER; setTextColor(cyan); textSize=11f },
                GridLayout.LayoutParams().apply { width=0; height=dp(38); columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f) })
        }
        val parts=month.split("-")
        val cal=Calendar.getInstance().apply { set(parts[0].toInt(),parts[1].toInt()-1,1) }
        val offset=cal.get(Calendar.DAY_OF_WEEK)-Calendar.SUNDAY
        val total=cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        repeat(offset) {
            grid.addView(TextView(this),GridLayout.LayoutParams().apply { width=0; height=dp(48); columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f) })
        }
        for(day in 1..total) {
            val date=String.format(Locale.US,"%04d-%02d-%02d",parts[0].toInt(),parts[1].toInt(),day)
            val count=entries.count { it.date==date }
            val cell=Button(this).apply {
                text=if(count>0) "$day\n$count" else day.toString()
                textSize=11f; isAllCaps=false; setTextColor(if(count>0)green else white); setPadding(0,0,0,0)
                setOnClickListener { dayDetails(date) }
            }
            grid.addView(cell,GridLayout.LayoutParams().apply {
                width=0; height=dp(52); columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f)
                setMargins(dp(1),dp(1),dp(1),dp(1))
            })
        }
        wrap.addView(grid)
        wrap.addView(t("اضغط على أي يوم لعرض حركاته وتفاصيله.",12,muted).apply { setPadding(0,dp(8),0,0) })
        AlertDialog.Builder(this).setTitle("تقويم ${monthTitle()}").setView(wrap).setPositiveButton("إغلاق",null).show()
    }

    private fun dayDetails(date:String) {
        val records=entries.filter { it.date==date }.sortedByDescending { it.id }
        val message=if(records.isEmpty()) "لا توجد حركات مسجلة في هذا اليوم." else records.joinToString("\n\n") { e ->
            buildString {
                append(e.type)
                if(e.checkIn!=null) append(" • الحضور ${e.checkIn}")
                if(e.checkOut!=null) append(" • الانصراف ${e.checkOut}")
                if(e.minutes>0) append(" • ${e.minutes} دقيقة")
                if(e.amount>0) append(" • ${"%.2f".format(Locale.US,e.amount)} ج.م")
                if(e.note.isNotBlank()) append("\n${e.note}")
            }
        }
        AlertDialog.Builder(this).setTitle(date).setMessage(message).setPositiveButton("حسنًا",null).show()
    }

    private fun annualReport() {
        val selectedYear=month.substring(0,4)
        val yearRecords=entries.filter { it.date.startsWith("$selectedYear-") }
        val yearAttendance=AttendanceSummaryCalculator.summarize(
            yearRecords.filter { it.type=="حضور وانصراف" }.map { it.date to it.minutes }
        )
        val lines=StringBuilder("تقرير سنة $selectedYear\n")
        var netTotal=0.0
        for(m in 1..12) {
            val key=String.format(Locale.US,"%s-%02d",selectedYear,m)
            val records=yearRecords.filter { it.date.startsWith(key) }
            val attendance=AttendanceSummaryCalculator.summarize(
                records.filter { it.type=="حضور وانصراف" }.map { it.date to it.minutes }
            )
            val late=records.filter{it.type=="تأخير"}.sumOf{it.minutes}
            val permission=records.filter{it.type=="إذن ساعة"}.sumOf{it.minutes}
            val overtime=records.filter{it.type=="إضافي"}.sumOf{it.minutes}
            val dayDeductions=AttendanceDeductionCalculator.calculate(records.map { it.date to it.type },selectedYear)
            val absentDays=dayDeductions.absenceDays
            val result=try { PayrollCalculator.calculate(PayrollInput(salary,workDays,hoursPerDay,late,permission,overtime,0.0,0.0,dayDeductions.unpaidLeaveDays,absentDays,dayDeductions.halfDays,dayDeductions.unpaidHalfLeaveDays)) } catch(_:Exception) { null }
            if(records.isNotEmpty()) {
                lines.append("\n${String.format(Locale.US,"%02d",m)}: ${records.size} حركة")
                if(attendance.attendanceDays>0) {
                    lines.append(" • حضور ${attendance.attendanceDays} يوم")
                    lines.append(" • ساعات فعلية ${"%.2f".format(Locale.US,attendance.totalMinutes/60.0)}")
                }
                if(result!=null) {
                    lines.append(" • صافي متوقع ${"%.2f".format(Locale.US,result.netExpected)} ج.م")
                    netTotal+=result.netExpected
                }
            }
        }
        lines.append("\n\nإجمالي الصافي المتوقع للأشهر التي بها سجلات: ${"%.2f".format(Locale.US,netTotal)} ج.م")
        lines.append("\nإجمالي أيام الحضور المسجلة: ${yearAttendance.attendanceDays} يوم")
        lines.append("\nإجمالي ساعات العمل الفعلية: ${"%.2f".format(Locale.US,yearAttendance.totalMinutes/60.0)} ساعة")
        lines.append("\nمتوسط ساعات يوم الحضور: ${"%.2f".format(Locale.US,if(yearAttendance.attendanceDays>0) yearAttendance.averageMinutesPerDay/60.0 else 0.0)} ساعة")
        lines.append("\nإجازات سنوية مسجلة: ${LeaveBalanceCalculator.usedLeaveUnits(yearRecords.map { it.date to it.type },selectedYear)} يوم")
        lines.append("\nإجازات بدون مرتب: ${LeaveBalanceCalculator.unpaidLeaveDays(yearRecords.map { it.date to it.type },selectedYear)} يوم")
        lines.append("\nتبديل إجازة: ${yearRecords.count{it.type=="تبديل إجازة"}} حركة")
        val yearDayDeductions=AttendanceDeductionCalculator.calculate(yearRecords.map { it.date to it.type },selectedYear)
        lines.append("\nإجمالي أيام الغياب المحتسبة: ${yearDayDeductions.absenceDays} يوم")
        lines.append("\nأنصاف الأيام بدون مرتب: ${yearDayDeductions.unpaidHalfLeaveDays} يوم")
        lines.append("\nأنصاف الأيام الأخرى: ${yearDayDeductions.halfDays} يوم")
        lines.append("\nملاحظة: الغياب ونصف اليوم يُخصمان عند تسجيلهما يدويًا، ولا يتم افتراض الغياب تلقائيًا.")
        AlertDialog.Builder(this).setTitle("التقرير السنوي").setMessage(lines.toString()).setPositiveButton("إغلاق",null).show()
    }

    private fun payrollRow(label:String,value:String,color:Int=white):LinearLayout {
        return LinearLayout(this).apply {
            orientation=0
            gravity=Gravity.CENTER_VERTICAL
            layoutDirection=View.LAYOUT_DIRECTION_RTL
            setPadding(dp(4),dp(9),dp(4),dp(9))
            addView(t(label,13,muted),LinearLayout.LayoutParams(0,-2,1f))
            addView(t(value,14,color,true))
        }
    }

    private fun payrollSection(title:String,rows:List<Pair<String,String>>):LinearLayout {
        return panel().apply {
            addView(t(title,15,cyan,true))
            rows.forEachIndexed { index,row ->
                if(index>0) addView(View(this@MainActivity).apply { setBackgroundColor(0x22334455) },
                    LinearLayout.LayoutParams(-1,dp(1)))
                addView(payrollRow(row.first,row.second))
            }
        }
    }

    private fun payroll() {
        val records=monthEntries()
        val late=records.filter{it.type=="تأخير"}.sumOf{it.minutes}
        val permission=records.filter{it.type=="إذن ساعة"}.sumOf{it.minutes}
        val overtime=records.filter{it.type=="إضافي"}.sumOf{it.minutes}
        val dayDeductions=AttendanceDeductionCalculator.calculate(records.map { it.date to it.type },month.substring(0,4))
        val unpaidLeaveDays=dayDeductions.unpaidLeaveDays
        val absentDays=dayDeductions.absenceDays
        val halfDays=dayDeductions.halfDays
        val attendance=AttendanceSummaryCalculator.summarize(
            records.filter { it.type=="حضور وانصراف" }.map { it.date to it.minutes }
        )
        val averageHours=if(attendance.attendanceDays>0) attendance.averageMinutesPerDay/60.0 else 0.0
        val result=try {
            PayrollCalculator.calculate(PayrollInput(salary,workDays,hoursPerDay,late,permission,overtime,0.0,0.0,unpaidLeaveDays,absentDays,halfDays,dayDeductions.unpaidHalfLeaveDays))
        } catch(e:Exception) {
            Toast.makeText(this,"راجع إعدادات المرتب وأيام العمل",Toast.LENGTH_LONG).show()
            return
        }
        fun money(value:Double)="%.2f ج.م".format(Locale.US,value)
        val content=LinearLayout(this).apply {
            orientation=1
            layoutDirection=View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16),dp(8),dp(16),dp(18))
        }
        content.addView(panel().apply {
            gravity=Gravity.CENTER
            addView(t("صافي المرتب المتوقع",14,muted).apply { gravity=Gravity.CENTER })
            addView(t(money(result.netExpected),29,green,true).apply {
                gravity=Gravity.CENTER
                setPadding(0,dp(5),0,dp(5))
            })
            addView(t("عن شهر ${monthTitle()}",12,muted).apply { gravity=Gravity.CENTER })
        })
        content.addView(payrollSection("أساس الحساب",listOf(
            "المرتب الأساسي" to money(salary),
            "قيمة يوم العمل" to money(result.dailyRate),
            "قيمة ساعة العمل" to money(result.hourlyRate),
            "ساعات العمل اليومية" to "$hoursPerDay ساعة",
            "أيام العمل بالشهر" to "$workDays يوم"
        )).apply { marginTop(this,dp(10)) })
        content.addView(payrollSection("الإضافات",listOf(
            "الإضافي ($overtime دقيقة)" to money(result.overtimePay),
            
        )).apply { marginTop(this,dp(10)) })
        content.addView(payrollSection("الخصومات",listOf(
            "التأخير ($late دقيقة)" to money(result.lateDeduction),
            "الأذونات ($permission دقيقة)" to money(result.permissionDeduction),
            "إجازة بدون مرتب ($unpaidLeaveDays يوم)" to money(result.unpaidLeaveDeduction),
            "نصف يوم بدون مرتب (${dayDeductions.unpaidHalfLeaveDays} نصف يوم)" to money(result.unpaidHalfLeaveDeduction),
            "الغياب ($absentDays يوم)" to money(result.absenceDeduction),
            "نصف يوم ($halfDays يوم)" to money(result.halfDayDeduction),
            
            "إجمالي الخصومات" to money(result.totalDeductions)
        )).apply { marginTop(this,dp(10)) })
        content.addView(payrollSection("ملخص الحضور",listOf(
            "أيام الحضور المسجلة" to "${attendance.attendanceDays} يوم",
            "إجمالي ساعات العمل" to "%.2f ساعة".format(Locale.US,attendance.totalMinutes/60.0),
            "متوسط ساعات يوم الحضور" to "%.2f ساعة".format(Locale.US,averageHours)
        )).apply { marginTop(this,dp(10)) })
        content.addView(t("الحساب تقديري ومبني على الحركات المسجلة للشهر المعروض، ولا يشمل أي بنود غير مسجلة.",
            11,muted).apply { setPadding(dp(4),dp(12),dp(4),0) })
        val scroll=ScrollView(this).apply {
            setBackgroundColor(bg)
            addView(content)
        }
        val dialog=AlertDialog.Builder(this)
            .setTitle("تفاصيل المرتب")
            .setView(scroll)
            .setPositiveButton("إغلاق",null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(cyan)
        }
        dialog.show()
    }
    private fun usedLeave()=LeaveBalanceCalculator.usedLeaveUnits(entries.map { it.date to it.type },year())
    private fun balance()=LeaveBalanceCalculator.remainingLeaveUnits(annualLeave,usedLeave())
    private fun monthEntries()=entries.filter{it.date.startsWith(month)}
    private fun load() {
        if (!secureStore.initialize()) {
            secureStorageReady = false
            return
        }
        val storedSalary=secureStore.getString("salary","0").toDoubleOrNull()
        salary=if(storedSalary!=null && storedSalary.isFinite() && storedSalary>=0.0) storedSalary else {
            localDataWarning=true; 0.0
        }
        workDays=secureStore.getInt("days",26).also { if(it !in 1..31) localDataWarning=true }.coerceIn(1,31)
        annualLeave=secureStore.getInt("leave",21).also { if(it !in 0..365) localDataWarning=true }.coerceIn(0,365)
        hoursPerDay=secureStore.getInt("hours_per_day",8).also { if(it !in 1..24) localDataWarning=true }.coerceIn(1,24)
        try {
            val array=JSONArray(secureStore.getString("entries","[]"))
            require(array.length()<=100_000) { "Too many local records" }
            val restored=mutableListOf<Entry>()
            val ids=HashSet<Long>()
            val dateFormat=SimpleDateFormat("yyyy-MM-dd",Locale.US).apply { isLenient=false }
            val timePattern=Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")
            for(i in 0 until array.length()) {
                val item=array.getJSONObject(i)
                val id=item.getLong("id")
                val date=item.getString("date")
                val type=item.getString("type")
                val parsed=dateFormat.parse(date)
                require(id>0 && ids.add(id) && parsed!=null && dateFormat.format(parsed)==date && type in types)
                val minutes=item.optInt("minutes",0)
                val amount=item.optDouble("amount",0.0)
                require(minutes>=0 && amount.isFinite() && amount>=0.0)
                val checkIn=item.optString("checkIn").takeIf { it.isNotBlank() }
                val checkOut=item.optString("checkOut").takeIf { it.isNotBlank() }
                require((checkIn==null)==(checkOut==null))
                if(checkIn!=null) {
                    val end=checkOut ?: throw IllegalArgumentException("Missing checkout")
                    require(timePattern.matches(checkIn) && timePattern.matches(end))
                    require(durationMinutes(checkIn,end)==minutes)
                }
                restored.add(Entry(id,date,type,item.optString("note",""),minutes,amount,checkIn,checkOut))
            }
            entries.addAll(restored)
        } catch(_:Exception) {
            entries.clear()
            localDataWarning=true
        }
    }
    private fun serializeEntries(source:List<Entry>):String {
        val array=JSONArray()
        source.forEach { e ->
            array.put(JSONObject().apply {
                put("id",e.id); put("date",e.date); put("type",e.type)
                put("note",e.note); put("minutes",e.minutes); put("amount",e.amount)
                if(e.checkIn!=null) put("checkIn",e.checkIn)
                if(e.checkOut!=null) put("checkOut",e.checkOut)
            })
        }
        return array.toString()
    }
    private fun save(){
        if (!secureStore.putString("entries",serializeEntries(entries))) {
            Toast.makeText(this,"تعذر حفظ السجلات المشفرة. راجع مساحة التخزين واحتفظ بنسخة احتياطية.",Toast.LENGTH_LONG).show()
        }
    }
    private fun durationMinutes(start:String,end:String)=AttendanceTimeCalculator.durationMinutes(start,end)
    private fun today()=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date())
    private fun year()=SimpleDateFormat("yyyy",Locale.US).format(Date())
    private fun monthKey()=SimpleDateFormat("yyyy-MM",Locale.US).format(Date())
    private fun monthTitle():String {val p=month.split("-");val c=Calendar.getInstance();c.set(p[0].toInt(),p[1].toInt()-1,1);return SimpleDateFormat("MMMM yyyy",Locale.ENGLISH).format(c.time)}
    private fun shift(n:Int){val p=month.split("-");val c=Calendar.getInstance();c.set(p[0].toInt(),p[1].toInt()-1,1);c.add(Calendar.MONTH,n);month=SimpleDateFormat("yyyy-MM",Locale.US).format(c.time);refresh()}
    private fun t(s:String,z:Int,c:Int,b:Boolean=false)=TextView(this).apply{text=s;textSize=z.toFloat();setTextColor(c);gravity=Gravity.RIGHT;if(b)setTypeface(typeface,Typeface.BOLD)}
    private fun panel()=LinearLayout(this).apply{orientation=1;setPadding(dp(15),dp(15),dp(15),dp(15));background=shape(0xFF111C2D.toInt(),18)}
    private fun actionButton(label:String,color:Int,onTap:()->Unit):Button = Button(this).apply { text=label; isAllCaps=false; textSize=13f; setTextColor(white); minHeight=dp(46); background=shape(color,13); stateListAnimator=null; setPadding(dp(10),dp(7),dp(10),dp(7)); setOnClickListener { onTap() } }
    private fun metric(label:String,value:String,color:Int)=LinearLayout(this).apply{orientation=1;setPadding(dp(8),dp(9),dp(8),dp(9));background=shape(0xFF1A273A.toInt(),12);addView(t(value,20,color,true));addView(t(label,10,muted))}
    private fun shape(c:Int,r:Int)=GradientDrawable().apply{setColor(c);cornerRadius=dp(r).toFloat()}
    private fun weight()=LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(3),dp(8),dp(3),0)}
    private fun marginTop(v:View,m:Int){v.layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=m}}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}
