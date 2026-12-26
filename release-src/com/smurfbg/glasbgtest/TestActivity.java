package com.smurfbg.glasbgtest;
import android.app.*;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.*;
import android.provider.Settings;
import android.speech.tts.*;
import android.view.*;
import android.widget.*;
import java.util.*;
public final class TestActivity extends Activity {
 private TextToSpeech tts; private TextView status; private EditText input;private Spinner picker;private Button speak;
 private static final String[] BG={"Жена 1","Мъж 1","Жена 2","Мъж 2","Жена 3","Мъж 3"};
 private static final String[] EN={"Female 1","Male 1","Female 2","Male 2","Female 3","Male 3"};
 private boolean bg;
 private String tr(String en,String b){return bg?b:en;}
 @Override public void onCreate(Bundle b){super.onCreate(b);
  bg="bg".equals(Locale.getDefault().getLanguage());
  SharedPreferences prefs=getSharedPreferences("voice_settings",MODE_PRIVATE);
  ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(1);int pad=(int)(16*getResources().getDisplayMetrics().density);root.setPadding(pad,pad*2,pad,pad);scroll.addView(root);setContentView(scroll);
  TextView title=new TextView(this);title.setText("Awaken Voice");title.setTextSize(26);root.addView(title);
  TextView sub=new TextView(this);sub.setText(tr("Bulgarian • Offline speech","Български • Офлайн синтез на реч"));sub.setTextSize(15);root.addView(sub);
  TextView voiceLabel=new TextView(this);voiceLabel.setText(tr("Default voice","Предпочитан глас"));voiceLabel.setTextSize(16);voiceLabel.setPadding(0,pad,0,0);root.addView(voiceLabel);
  status=new TextView(this);status.setText(tr("Connecting to the speech engine…","Подготовка на синтезатора…"));root.addView(status);
  picker=new Spinner(this);picker.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,bg?BG:EN));picker.setSelection(Math.max(0,Arrays.asList(GlasService.IDS).indexOf(prefs.getString("preferred","woman2"))));root.addView(picker);
  picker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> v,View view,int i,long id){prefs.edit().putString("preferred",GlasService.IDS[i]).apply();}public void onNothingSelected(AdapterView<?> v){}});
  TextView sampleLabel=new TextView(this);sampleLabel.setText(tr("Sample text","Текст за прослушване"));sampleLabel.setTextSize(16);sampleLabel.setPadding(0,pad,0,0);root.addView(sampleLabel);
  input=new EditText(this);input.setGravity(Gravity.TOP);input.setMinLines(5);input.setText("Здравейте! Добре дошли в Awaken Voice. С естествено звучене можете да слушате книги, статии и други текстове.\n\nИзберете гласа, който ви допада най-много. Всичко се обработва на вашето устройство, дори без интернет.");root.addView(input);
  speak=new Button(this);speak.setText(tr("PREVIEW VOICE","ПРОСЛУШАЙ ГЛАСА"));speak.setEnabled(false);root.addView(speak);
  Button stop=new Button(this);stop.setText(tr("STOP","СТОП"));root.addView(stop);stop.setOnClickListener(v->{if(tts!=null)tts.stop();status.setText(tr("Stopped","Спряно"));});
  Button settings=new Button(this);settings.setText(tr("ANDROID SPEECH SETTINGS","НАСТРОЙКИ ЗА СИНТЕЗ НА РЕЧ"));root.addView(settings);settings.setOnClickListener(v->{try{startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(Exception e){startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}});
  TextView note=new TextView(this);note.setText(tr("To use this voice in other apps, select Awaken Voice as the preferred text-to-speech engine in Android. Your voice choice is saved automatically. Apps already reading may need to restart playback.","За да използвате гласа в други приложения, изберете Awaken Voice като предпочитан синтезатор в Android. Избраният глас се запазва автоматично. При вече започнало четене може да се наложи да го стартирате отново."));root.addView(note);
  Button privacy=new Button(this);privacy.setText(tr("PRIVACY & CREDITS","ПОВЕРИТЕЛНОСТ И АВТОРИ"));root.addView(privacy);privacy.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Privacy & credits","Поверителност и автори")).setMessage(tr("Text is processed locally. No accounts, ads, analytics or online synthesis. The model comes from BGM TTS 3 Fast by Mony Dochev / BRAIN++ (CC BY 4.0); adapted from Sebastian Bodza, Kartoffel-TinyVoca. Stress and browser code are MIT. This is an independent Android adaptation, not an official app by the model authors.","Текстът се обработва локално. Няма профили, реклами, анализи или онлайн синтез. Модел: BGM TTS 3 Fast от Мони Дочев / BRAIN++ (CC BY 4.0), адаптиран от Sebastian Bodza, Kartoffel-TinyVoca. Моделът за ударения и браузърният код са MIT. Това е независима Android адаптация, а не официално приложение на авторите.")+"\n\nhttps://huggingface.co/monydochev/bgmtts3-fast\nhttps://creativecommons.org/licenses/by/4.0/\nONNX Runtime Web (MIT)\neSpeak NG (GPL-3.0+) / phonemizer wrapper (Apache-2.0).\nhttps://github.com/dimacurrentai/offline-speech/tree/9fdb771e5bfeec518ed7e9f7afc0f27985623a97\nhttps://github.com/espeak-ng/espeak-ng/tree/890071ff30231883d761e4d59edabd6d69faf159\nhttps://github.com/skotarov/awaken-voice/releases/tag/v1.0").setNeutralButton(tr("Privacy policy","Политика за поверителност"),(d,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://skotarov.github.io/awaken-voice/privacy.html")));}catch(Exception e){new AlertDialog.Builder(this).setMessage("https://skotarov.github.io/awaken-voice/privacy.html").setPositiveButton("OK",null).show();}}).setPositiveButton("OK",null).show());
  tts=new TextToSpeech(this,result->runOnUiThread(()->{status.setText(result==TextToSpeech.SUCCESS?tr("Ready","Готов"):tr("Connection failed","Неуспешна връзка"));speak.setEnabled(result==TextToSpeech.SUCCESS);}),getPackageName());
  speak.setOnClickListener(v->{if(tts==null)return;String vid="glas-bg-"+GlasService.IDS[picker.getSelectedItemPosition()];for(Voice voice:tts.getVoices()==null?Collections.<Voice>emptySet():tts.getVoices())if(voice.getName().equals(vid)){tts.setVoice(voice);break;}status.setText(tr("Preparing audio…","Подготвя звук…"));tts.speak(input.getText().toString(),TextToSpeech.QUEUE_FLUSH,null,"voice-preview");});
  tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){public void onStart(String s){runOnUiThread(()->status.setText(tr("Reading…","Чете…")));}public void onDone(String s){runOnUiThread(()->status.setText(tr("Done","Готово")));}public void onError(String s){runOnUiThread(()->status.setText(tr("Speech error","Грешка при четене.")));}});
 }
 @Override protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
}
