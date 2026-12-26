package com.smurfbg.glasbgtest;
import android.speech.tts.*;
import android.os.*;
import android.media.AudioFormat;
import android.webkit.*;
import android.util.*;
import org.json.JSONObject;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
public final class GlasService extends TextToSpeechService {
 static final String[] IDS={"woman","man","woman2","man2","woman3","man3"};
 private static final String PREFIX="glas-bg-";
 private static final int PREFILL_BYTES=24000*2*6;
 private String preferred(){String v=getSharedPreferences("voice_settings",MODE_PRIVATE).getString("preferred","woman2");return Arrays.asList(IDS).contains(v)?v:"woman2";}
 private final Handler ui=new Handler(Looper.getMainLooper());
 private final AtomicInteger seq=new AtomicInteger();
 private volatile Work current;
 private volatile WebView web;
 private volatile LocalAssets server;
 private volatile CountDownLatch ready=new CountDownLatch(1);
 private volatile String initError=null;
 private volatile boolean initialized=false;
 private static final class Work {
  final int id; final LinkedBlockingQueue<byte[]> chunks=new LinkedBlockingQueue<>();volatile boolean stopped,failed;
  Work(int id){this.id=id;}
 }
 @Override public void onCreate(){super.onCreate();ui.post(this::boot);}
 private void boot(){try{
  server=new LocalAssets(getAssets());
  web=new WebView(this);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  web.addJavascriptInterface(new Bridge(),"AndroidBridge");
  final String base=server.base();
  web.setWebViewClient(new WebViewClient(){
    @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return !r.getUrl().toString().startsWith(base);}
    @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
      if(r.getUrl().toString().startsWith(base))return null;
      return new WebResourceResponse("text/plain","utf-8",403,"Forbidden",Collections.emptyMap(),new java.io.ByteArrayInputStream(new byte[0]));
    }
    @Override public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame()){initError=e.getDescription().toString();ready.countDown();}}
  });
  web.loadUrl(base+"index.html");
 }catch(Exception e){initError=e.toString();ready.countDown();Log.e("GlasBG","init",e);}}
 public final class Bridge {
  @JavascriptInterface public void status(String msg){Log.d("GlasBG",msg);}
  @JavascriptInterface public void ready(){initialized=true;ready.countDown();}
  @JavascriptInterface public void chunk(int id,String data){Work w=current;if(w!=null&&w.id==id&&!w.stopped){try{w.chunks.offer(android.util.Base64.decode(data,android.util.Base64.DEFAULT));}catch(IllegalArgumentException ex){w.failed=true;w.chunks.offer(new byte[0]);}}}
  @JavascriptInterface public void finished(int id){Work w=current;if(w!=null&&w.id==id)w.chunks.offer(new byte[0]);}
  @JavascriptInterface public void failed(int id,String msg){Log.e("GlasBG",msg);if(!initialized){initError=msg;ready.countDown();}Work w=current;if(w!=null&&w.id==id){w.failed=true;w.chunks.offer(new byte[0]);}}
 }
 @Override protected String[] onGetLanguage(){return new String[]{"bul","BGR",""};}
 @Override protected int onIsLanguageAvailable(String lang,String country,String variant){if(!"bul".equals(lang)&&!"bg".equals(lang))return TextToSpeech.LANG_NOT_SUPPORTED;return country==null||country.isEmpty()?TextToSpeech.LANG_AVAILABLE:("BGR".equals(country)||"BG".equals(country))?TextToSpeech.LANG_COUNTRY_AVAILABLE:TextToSpeech.LANG_AVAILABLE;}
 @Override protected int onLoadLanguage(String lang,String c,String v){return onIsLanguageAvailable(lang,c,v);}
 @Override public List<Voice> onGetVoices(){List<Voice> out=new ArrayList<>();for(String id:IDS)out.add(new Voice(PREFIX+id,new Locale("bg","BG"),Voice.QUALITY_HIGH,Voice.LATENCY_HIGH,false,Collections.emptySet()));return out;}
 @Override public String onGetDefaultVoiceNameFor(String lang,String c,String v){return onIsLanguageAvailable(lang,c,v)>=0?PREFIX+preferred():null;}
 @Override public int onIsValidVoiceName(String name){return name!=null&&name.startsWith(PREFIX)&&Arrays.asList(IDS).contains(name.substring(PREFIX.length()))?TextToSpeech.SUCCESS:TextToSpeech.ERROR;}
 @Override public int onLoadVoice(String name){return onIsValidVoiceName(name);}
 @Override protected void onSynthesizeText(SynthesisRequest r,SynthesisCallback cb){
  final Work w=new Work(seq.incrementAndGet());current=w;
  try {
   long until=SystemClock.elapsedRealtime()+90000;while(!w.stopped&&SystemClock.elapsedRealtime()<until&&!ready.await(250,TimeUnit.MILLISECONDS)){}if(w.stopped)return;if(initError!=null||!initialized){cb.error(TextToSpeech.ERROR_SERVICE);return;}
   if(w.stopped)return;
   String chosen=r.getVoiceName();if(chosen==null||!chosen.startsWith(PREFIX))chosen=PREFIX+preferred();
   String voice=chosen.substring(PREFIX.length());if(!Arrays.asList(IDS).contains(voice))voice=preferred();
   String text=r.getCharSequenceText().toString();
   if(text.trim().isEmpty()){cb.start(24000,AudioFormat.ENCODING_PCM_16BIT,1);cb.done();return;}
   final String script="window.runSpeech("+w.id+","+JSONObject.quote(text)+","+JSONObject.quote(voice)+","+Math.min(2.0,Math.max(0.5,r.getSpeechRate()/100.0))+")";
   ui.post(()->{if(web!=null&&!w.stopped)web.evaluateJavascript(script,null);});
   // Fill an initial speech buffer before starting the system audio track.
   // The worker continues producing later sentences while this buffer plays.
   final ArrayList<byte[]> prefill=new ArrayList<>();
   int buffered=0; boolean eof=false;
   while(!w.stopped&&buffered<PREFILL_BYTES){
    byte[] b=w.chunks.poll(90,TimeUnit.SECONDS);
    if(w.stopped)return;
    if(b==null||w.failed){cb.error(TextToSpeech.ERROR_SYNTHESIS);return;}
    if(b.length==0){eof=true;break;}
    prefill.add(b);buffered+=b.length;
   }
   if(w.stopped)return;
   if(cb.start(24000,AudioFormat.ENCODING_PCM_16BIT,1)!=TextToSpeech.SUCCESS)return;
   for(byte[] b:prefill)if(!output(w,cb,b))return;
   prefill.clear();
   if(eof){if(!w.stopped)cb.done();return;}
   while(!w.stopped){
    byte[] b=w.chunks.poll(90,TimeUnit.SECONDS);
    if(w.stopped)return;
    if(b==null||w.failed){cb.error(TextToSpeech.ERROR_SYNTHESIS);return;}
    if(b.length==0){cb.done();return;}
    if(!output(w,cb,b))return;
   }
  }catch(Exception e){if(!w.stopped)cb.error(TextToSpeech.ERROR_SYNTHESIS);Log.e("GlasBG","synth",e);}finally{if(current==w)current=null;}
 }
 private static boolean output(Work w,SynthesisCallback cb,byte[] b){
  final int size=Math.max(2,cb.getMaxBufferSize()&~1);
  for(int off=0;off<b.length&&!w.stopped;off+=size)if(cb.audioAvailable(b,off,Math.min(size,b.length-off))!=TextToSpeech.SUCCESS)return false;
  return !w.stopped;
 }
 @Override protected void onStop(){Work w=current;if(w!=null){w.stopped=true;w.chunks.clear();w.chunks.offer(new byte[0]);ui.post(()->{if(web!=null)web.evaluateJavascript("window.stopSpeech("+w.id+")",null);});}}
 @Override public void onDestroy(){onStop();ui.post(()->{if(web!=null){web.removeJavascriptInterface("AndroidBridge");web.destroy();web=null;}if(server!=null){server.close();server=null;}});super.onDestroy();}
}
