package com.aia.personal
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.Executors
import com.google.firebase.auth.FirebaseAuth

class MainActivity : Activity(), TextToSpeech.OnInitListener {
 private val prefs by lazy { getSharedPreferences("aia_local",MODE_PRIVATE) }
 private val executor=Executors.newSingleThreadExecutor()
 private lateinit var messages:LinearLayout; private lateinit var input:EditText; private lateinit var scroll:ScrollView
 private lateinit var send:ImageButton; private lateinit var status:TextView; private lateinit var welcome:LinearLayout
 private var tts:TextToSpeech?=null; private var ttsReady=false
 private var endpoint="https://api.openai.com/v1"; private var model="gpt-4o-mini"
 private val bg=Color.rgb(8,12,23); private val panel=Color.rgb(19,27,43); private val accent=Color.rgb(111,151,255); private val muted=Color.rgb(157,172,199)
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);if(FirebaseAuth.getInstance().currentUser==null){startActivity(Intent(this,AuthActivity::class.java));finish();return};endpoint=prefs.getString("endpoint",endpoint)?:endpoint;model=prefs.getString("model",model)?:model;tts=TextToSpeech(this,this);buildUi();restoreMessages();refreshStatus()}
 override fun onInit(code:Int){ttsReady=code==TextToSpeech.SUCCESS;if(ttsReady)tts?.language=Locale("id","ID")}
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
 private fun shape(c:Int,r:Int=20)=GradientDrawable().apply{setColor(c);cornerRadius=dp(r).toFloat()}
 private fun txt(s:String,z:Float,c:Int,b:Boolean=false)=TextView(this).apply{text=s;textSize=z;setTextColor(c);if(b)setTypeface(typeface,Typeface.BOLD)}
 private fun buildUi(){
  val root=LinearLayout(this).apply{orientation=1;setPadding(dp(18),dp(14),dp(18),dp(12));setBackgroundColor(bg)}
  val head=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
  head.addView(TextView(this).apply{text="✦";textSize=25f;gravity=Gravity.CENTER;setTextColor(Color.WHITE);background=shape(accent,17)},LinearLayout.LayoutParams(dp(48),dp(48)))
  val brand=LinearLayout(this).apply{orientation=1;setPadding(dp(12),0,0,0)}
  brand.addView(txt("AIA",24f,Color.WHITE,true));brand.addView(txt("AI PERSONAL COMPANION",10f,muted,true))
  head.addView(brand,LinearLayout.LayoutParams(0,-2,1f))
  head.addView(txt("⚙",18f,muted,true).apply{setPadding(dp(9),dp(10),dp(9),dp(10));contentDescription="Pengaturan AI";setOnClickListener{startActivity(Intent(this@MainActivity,SettingsActivity::class.java))}})
  head.addView(txt("Keluar",11f,muted,true).apply{setPadding(dp(8),dp(10),dp(8),dp(10));setOnClickListener{FirebaseAuth.getInstance().signOut();startActivity(Intent(this@MainActivity,AuthActivity::class.java));finish()}})
  head.addView(txt("✧ MEMORI AKTIF",11f,Color.rgb(177,207,255),true).apply{setPadding(dp(12),dp(10),dp(12),dp(10));background=shape(Color.rgb(25,43,69),18)})
  root.addView(head)
  status=txt("● Menyiapkan…",12f,muted).apply{setPadding(dp(2),dp(14),0,dp(10))};root.addView(status)
  scroll=ScrollView(this).apply{clipToPadding=false;setFillViewport(true)}
  val frame=FrameLayout(this);messages=LinearLayout(this).apply{orientation=1;setPadding(0,dp(5),0,dp(12))}
  frame.addView(messages,FrameLayout.LayoutParams(-1,-2))
  welcome=LinearLayout(this).apply{orientation=1;setPadding(dp(4),dp(26),dp(4),dp(18))}
  welcome.addView(txt("Selamat datang kembali,",15f,muted))
  welcome.addView(txt("Ansori 👋",31f,Color.WHITE,true).apply{setPadding(0,dp(4),0,dp(8))})
  welcome.addView(txt("Apa yang ingin kita jelajahi hari ini?",15f,muted).apply{setPadding(0,0,0,dp(20))})
  val hero=LinearLayout(this).apply{orientation=1;setPadding(dp(18),dp(18),dp(18),dp(18));background=shape(Color.rgb(24,35,57),25)}
  hero.addView(txt("✦  TEMAN PINTAR ANDA",11f,Color.rgb(164,193,255),true))
  hero.addView(txt("Ide. Cerita. Solusi.\nSemuanya dimulai dari sini.",20f,Color.WHITE,true).apply{setPadding(0,dp(10),0,dp(7))})
  hero.addView(txt("Tanyakan apa pun, AIA siap menemani.",13f,muted));welcome.addView(hero)
  welcome.addView(txt("MULAI DENGAN",10f,muted,true).apply{setPadding(dp(2),dp(22),0,dp(10))})
  listOf("Bantu saya merencanakan hari","Jelaskan sesuatu dengan sederhana","Mari brainstorming ide baru").forEach{p->welcome.addView(txt("✧   "+p+"     ↗",14f,Color.WHITE).apply{setPadding(dp(16),dp(16),dp(12),dp(16));background=shape(panel,18);setOnClickListener{input.setText(p);input.setSelection(input.text.length)}},LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(9)})}
  frame.addView(welcome,FrameLayout.LayoutParams(-1,-1));scroll.addView(frame);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  val composer=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(dp(8),dp(6),dp(6),dp(6));background=shape(panel,24)}
  input=EditText(this).apply{hint="Ketik pesan untuk AIA…";textSize=15f;setTextColor(Color.WHITE);setHintTextColor(muted);setBackgroundColor(Color.TRANSPARENT);setPadding(dp(12),dp(9),dp(6),dp(9));imeOptions=EditorInfo.IME_ACTION_SEND;setOnEditorActionListener{_,a,_->if(a==EditorInfo.IME_ACTION_SEND){sendMessage();true}else false}}
  composer.addView(input,LinearLayout.LayoutParams(0,-2,1f))
  composer.addView(ImageButton(this).apply{setImageResource(android.R.drawable.ic_btn_speak_now);contentDescription="Voice input";background=shape(Color.rgb(35,48,72),16);setColorFilter(Color.WHITE);setOnClickListener{voice()}},LinearLayout.LayoutParams(dp(44),dp(44)).apply{rightMargin=dp(6)})
  send=ImageButton(this).apply{setImageResource(android.R.drawable.ic_menu_send);contentDescription="Kirim";background=shape(accent,16);setColorFilter(Color.WHITE);setOnClickListener{sendMessage()}}
  composer.addView(send,LinearLayout.LayoutParams(dp(46),dp(46)));root.addView(composer,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(10)})
  root.addView(txt("Percakapan dan memori tersimpan di perangkat",10f,muted).apply{gravity=Gravity.CENTER;setPadding(0,dp(9),0,0)})
  setContentView(root)
 }
 private fun refreshStatus(){status.text=if(AiGateway.configured(this))"● ONLINE · "+model else "● SIAP · provider AI belum tersambung";status.setTextColor(if(AiGateway.configured(this))Color.rgb(113,225,177)else muted)}
 private fun voice(){try{startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,"id-ID");putExtra(RecognizerIntent.EXTRA_PROMPT,"Silakan bicara dengan AIA")},7301)}catch(e:Exception){Toast.makeText(this,"Pengenalan suara tidak tersedia",Toast.LENGTH_LONG).show()}}
 @Deprecated("legacy result")
 override fun onActivityResult(r:Int,c:Int,d:Intent?){super.onActivityResult(r,c,d);if(r==7301&&c==RESULT_OK){val s=d?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty();if(s.isNotBlank()){input.setText(s);sendMessage()}}}
 private fun remember(s:String){val l=s.lowercase();if(listOf("ingat bahwa","ingat ya","saya suka","aku suka","preferensi saya","nama saya","proyek saya","saya sedang membuat").none{l.contains(it)}||l.contains("password")||l.contains("api key"))return;val a=JSONArray(prefs.getString("memories","[]"));val v=s.trim().take(240);if(v.length<8||(0 until a.length()).any{a.optString(it).equals(v,true)})return;a.put(v);prefs.edit().putString("memories",a.toString()).apply()}
 private fun sendMessage(){val s=input.text.toString().trim();if(s.isEmpty())return;input.setText("");welcome.visibility=View.GONE;addMessage("Kamu",s);remember(s);persist();if(!AiGateway.configured(this)){addMessage("AIA","Pesanmu tersimpan di perangkat. Untuk balasan generatif online, AIA masih membutuhkan provider AI yang dikonfigurasi secara aman. Aku tidak akan berpura-pura sedang menjawab dengan model AI.");persist();return};requestAi()}
 private fun requestAi(){send.isEnabled=false;val h=JSONArray();val m=JSONArray(prefs.getString("memories","[]"));val mp=if(m.length()>0)"Memori personal yang dinyatakan pengguna (gunakan relevan dan jangan ungkap sembarangan): "+(0 until m.length()).joinToString("; "){m.optString(it)}else"";h.put(JSONObject().put("role","system").put("content","Kamu AIA, asisten personal Indonesia yang hangat, cerdas, jujur. "+mp));val a=JSONArray(prefs.getString("history","[]"));for(i in 0 until a.length()){val o=a.optJSONObject(i)?:continue;val w=o.optString("who");val b=o.optString("body");if(w=="Kamu")h.put(JSONObject().put("role","user").put("content",b));if(w=="AIA"&&!b.startsWith("Pesanmu tersimpan"))h.put(JSONObject().put("role","assistant").put("content",b))}
  executor.execute{try{val ans=AiGateway.ask(this,endpoint,model,h);runOnUiThread{addMessage("AIA",ans);persist();if(ttsReady)tts?.speak(ans,TextToSpeech.QUEUE_FLUSH,null,"aia");send.isEnabled=true}}catch(e:Exception){runOnUiThread{addMessage("AIA","Koneksi gagal: "+(e.message?: "periksa jaringan atau kuota provider"));persist();send.isEnabled=true}}}
 }
 private fun addMessage(w:String,b:String){val box=LinearLayout(this).apply{orientation=1;setPadding(dp(15),dp(12),dp(15),dp(12));background=shape(if(w=="Kamu")Color.rgb(37,55,87)else panel,20)};box.addView(txt(if(w=="Kamu")"ANDA"else"✦  AIA",10f,if(w=="Kamu")Color.rgb(181,204,255)else Color.rgb(147,177,255),true));box.addView(txt(b,15f,Color.WHITE).apply{setPadding(0,dp(6),0,0)});val holder=LinearLayout(this).apply{gravity=if(w=="Kamu")Gravity.END else Gravity.START};holder.addView(box,LinearLayout.LayoutParams(-1,-2));messages.addView(holder,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(10)});scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}}
 private fun persist(){val a=JSONArray();for(i in 0 until messages.childCount){val h=messages.getChildAt(i)as?LinearLayout?:continue;val b=h.getChildAt(0)as?LinearLayout?:continue;if(b.childCount>=2){val who=(b.getChildAt(0)as TextView).text.toString();val body=(b.getChildAt(1)as TextView).text.toString();a.put(JSONObject().put("who",if(who=="ANDA")"Kamu"else"AIA").put("body",body))}};prefs.edit().putString("history",a.toString()).apply()}
 private fun restoreMessages(){val a=JSONArray(prefs.getString("history","[]"));for(i in 0 until a.length()){val o=a.optJSONObject(i)?:continue;addMessage(o.optString("who","AIA"),o.optString("body",""))};if(a.length()>0)welcome.visibility=View.GONE}
 override fun onDestroy(){executor.shutdown();tts?.stop();tts?.shutdown();super.onDestroy()}
}
