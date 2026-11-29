package com.mbijani.qtc

import android.app.Activity
import android.os.Bundle
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType
import java.util.Locale
import kotlin.math.cbrt
import kotlin.math.sqrt

class MainActivity : Activity() {
    private lateinit var qtInput: EditText
    private lateinit var rrInput: EditText
    private lateinit var speedSpinner: Spinner
    private lateinit var sexSpinner: Spinner
    private lateinit var resultBox: LinearLayout
    private lateinit var prefs: android.content.SharedPreferences
    private var resultText = ""
    private val teal = Color.rgb(23, 107, 103)
    private val dark = Color.rgb(24, 39, 48)
    private val muted = Color.rgb(94, 108, 116)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("qtc_values", Context.MODE_PRIVATE)
        buildUi()
        restoreValues()
        calculate()
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun matchWrap() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(246,248,249)); layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20),dp(22),dp(20),dp(28)); layoutDirection = View.LAYOUT_DIRECTION_RTL }
        content.addView(TextView(this).apply { text="محاسبه‌گر QTc"; textSize=27f; setTextColor(dark); typeface=Typeface.DEFAULT_BOLD; gravity=Gravity.CENTER }, matchWrap())
        content.addView(TextView(this).apply { text="محاسبه QT تصحیح‌شده با فرمول‌های Bazett و Fridericia"; textSize=13f; setTextColor(muted); gravity=Gravity.CENTER; setPadding(0,dp(6),0,dp(22)) }, matchWrap())
        qtInput = numberInput("تعداد خانه‌های کوچک QT", "مثلاً 10")
        rrInput = numberInput("تعداد خانه‌های کوچک RR", "مثلاً 20")
        addField(content,"QT (خانه کوچک)",qtInput); addField(content,"RR (خانه کوچک)",rrInput)
        addLabel(content,"سرعت کاغذ ECG")
        speedSpinner = spinner(listOf("25 mm/s","50 mm/s")); content.addView(speedSpinner,matchWrap())
        addLabel(content,"جنسیت (برای تفسیر حدود مرجع)")
        sexSpinner = spinner(listOf("مرد","زن")); content.addView(sexSpinner,matchWrap())
        content.addView(Button(this).apply { text="محاسبه QTc"; isAllCaps=false; textSize=16f; setTextColor(Color.WHITE); setBackgroundColor(teal); setOnClickListener { calculate() } }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,dp(52)).apply { topMargin=dp(20) })
        resultBox = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(16),dp(16),dp(16),dp(16)); setBackgroundColor(Color.WHITE) }
        content.addView(resultBox,LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin=dp(18) })
        content.addView(Button(this).apply { text="کپی نتایج"; isAllCaps=false; setOnClickListener {
            if(resultText.isNotBlank()){ val cb=getSystemService(CLIPBOARD_SERVICE) as ClipboardManager; cb.setPrimaryClip(ClipData.newPlainText("QTc results",resultText)); Toast.makeText(this@MainActivity,"نتایج کپی شد",Toast.LENGTH_SHORT).show() }
        } },matchWrap())
        content.addView(TextView(this).apply { text="نکته: Bazett در ضربان‌های بالا ممکن است QTc را بیش‌ازحد و در ضربان‌های پایین کمتر از واقع تصحیح کند. تفسیر نهایی باید با توجه به ECG و شرایط بالینی انجام شود. این ابزار جایگزین قضاوت پزشک نیست."; textSize=12f; setTextColor(muted); setPadding(0,dp(18),0,0) },matchWrap())
        scroll.addView(content); root.addView(scroll); setContentView(root)
        speedSpinner.onItemSelectedListener = object: AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long){ saveValues(); calculate() }
        }
        sexSpinner.onItemSelectedListener = object: AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long){ calculate() }
        }
    }
    private fun numberInput(label:String,hintText:String)=EditText(this).apply { hint=hintText; contentDescription=label; textSize=17f; inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL; singleLine=true; setPadding(dp(12),dp(12),dp(12),dp(12)); textAlignment=View.TEXT_ALIGNMENT_VIEW_START; setBackgroundColor(Color.WHITE) }
    private fun addField(parent:LinearLayout,label:String,field:EditText){ addLabel(parent,label); parent.addView(field,LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,dp(54)).apply{bottomMargin=dp(8)}); field.addTextChangedListener(SimpleWatcher{saveValues()}) }
    private fun addLabel(parent:LinearLayout,text:String){ parent.addView(TextView(this).apply{text=textSize.let{14f}; this.text=text; setTextColor(dark); typeface=Typeface.DEFAULT_BOLD; setPadding(0,dp(12),0,dp(7))},matchWrap()) }
    private fun spinner(items:List<String>)=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,items);setPadding(dp(8),dp(4),dp(8),dp(4))}
    private fun restoreValues(){ qtInput.setText(prefs.getString("qt","")); rrInput.setText(prefs.getString("rr","")); speedSpinner.setSelection(prefs.getInt("speed",0)); sexSpinner.setSelection(prefs.getInt("sex",0)) }
    private fun saveValues(){ if(!::prefs.isInitialized||!::qtInput.isInitialized||!::rrInput.isInitialized)return; prefs.edit().putString("qt",qtInput.text.toString()).putString("rr",rrInput.text.toString()).putInt("speed",if(::speedSpinner.isInitialized)speedSpinner.selectedItemPosition else 0).putInt("sex",if(::sexSpinner.isInitialized)sexSpinner.selectedItemPosition else 0).apply() }
    private fun calculate(){
        if(!::qtInput.isInitialized||!::rrInput.isInitialized||!::resultBox.isInitialized)return
        val q=qtInput.text.toString().toDoubleOrNull(); val r=rrInput.text.toString().toDoubleOrNull(); resultBox.removeAllViews()
        if(q==null||r==null||q<=0||r<=0){ addResultLine("برای محاسبه، تعداد خانه‌های QT و RR را وارد کنید.",muted,false); resultText=""; return }
        val ms=if(speedSpinner.selectedItemPosition==1)20.0 else 40.0
        val qt=q*ms/1000.0; val rr=r*ms/1000.0; val hr=60.0/rr
        val b=qt/sqrt(rr)*1000.0; val f=qt/cbrt(rr)*1000.0; val limit=if(sexSpinner.selectedItemPosition==1)460.0 else 450.0
        addResultLine("نتایج",dark,true,20f); addResultLine("QT واقعی: ${fmt(qt*1000)} ms",dark,true)
        addResultLine("RR: ${fmt(rr*1000)} ms",dark,true); addResultLine("ضربان قلب تقریبی: ${fmt(hr)} /min",muted,false)
        addResultLine("QTc با فرمول Bazett: ${fmt(b)} ms — ${interpret(b,limit)}",statusColor(b,limit),true)
        addResultLine("QTc با فرمول Fridericia: ${fmt(f)} ms — ${interpret(f,limit)}",statusColor(f,limit),true)
        addResultLine("حد مرجع تقریبی: مردان کمتر از 450 و زنان کمتر از 460 میلی‌ثانیه",muted,false)
        resultText="QT: ${fmt(qt*1000)} ms\nRR: ${fmt(rr*1000)} ms\nHR: ${fmt(hr)} /min\nQTc Bazett: ${fmt(b)} ms\nQTc Fridericia: ${fmt(f)} ms"; saveValues()
    }
    private fun interpret(v:Double,limit:Double)=when{v>=500->"طولانی‌شده؛ ≥500 نگران‌کننده";v>limit->"بالاتر از حد مرجع";else->"در محدوده معمول"}
    private fun statusColor(v:Double,limit:Double)=if(v>=500)Color.rgb(183,45,45) else if(v>limit)Color.rgb(190,112,20) else Color.rgb(23,125,79)
    private fun fmt(v:Double)=String.format(Locale.US,"%.1f",v)
    private fun addResultLine(text:String,color:Int,bold:Boolean,size:Float=14f){ resultBox.addView(TextView(this).apply{this.text=text;textSize=size;setTextColor(color);if(bold)typeface=Typeface.DEFAULT_BOLD;setPadding(0,dp(5),0,dp(5));textDirection=View.TEXT_DIRECTION_FIRST_STRONG},matchWrap()) }
}
