package com.smurfbg.glasbgtest;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import java.util.ArrayList;
public final class CheckDataActivity extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b);Intent r=new Intent();ArrayList<String> a=new ArrayList<>();a.add("bul-BGR");r.putStringArrayListExtra(TextToSpeech.Engine.EXTRA_AVAILABLE_VOICES,a);r.putStringArrayListExtra(TextToSpeech.Engine.EXTRA_UNAVAILABLE_VOICES,new ArrayList<String>());setResult(TextToSpeech.Engine.CHECK_VOICE_DATA_PASS,r);finish();}
}
