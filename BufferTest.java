import java.util.*;
import java.util.concurrent.*;
class BufferTest {
 static final int PREFILL_BYTES=24000*2*6;
 static class TextToSpeech { static final int SUCCESS=0,ERROR_SYNTHESIS=-1; }
 static class AudioFormat { static final int ENCODING_PCM_16BIT=2; }
 static class Work { boolean stopped,failed; LinkedBlockingQueue<byte[]> chunks=new LinkedBlockingQueue<>(); }
 static class SynthesisCallback {
  Work w; int startRemaining=-1, starts=0, doneCount=0, errors=0, bytes=0;
  SynthesisCallback(Work w){this.w=w;}
  int start(int sr,int enc,int ch){if(sr!=24000||enc!=2||ch!=1)throw new AssertionError();starts++;startRemaining=w.chunks.size();return 0;}
  int getMaxBufferSize(){return 4096;}
  int audioAvailable(byte[] b,int off,int n){if(starts!=1||n>4096)throw new AssertionError();bytes+=n;return 0;}
  void done(){doneCount++;}
  void error(int e){errors++;}
 }
 static void run(Work w,SynthesisCallback cb)throws Exception {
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
}
 private static boolean output(Work w,SynthesisCallback cb,byte[] b){
  final int size=Math.max(2,cb.getMaxBufferSize()&~1);
  for(int off=0;off<b.length&&!w.stopped;off+=size)if(cb.audioAvailable(b,off,Math.min(size,b.length-off))!=TextToSpeech.SUCCESS)return false;
  return !w.stopped;
 }
 static void chk(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  Work longW=new Work();for(int i=0;i<20;i++)longW.chunks.add(new byte[24000]);longW.chunks.add(new byte[0]);SynthesisCallback a=new SynthesisCallback(longW);run(longW,a);chk(a.starts==1&&a.startRemaining==9&&a.bytes==480000&&a.doneCount==1&&a.errors==0);System.out.println("PASS long: starts after 6s, preserves all PCM");
  Work shortW=new Work();shortW.chunks.add(new byte[48000]);shortW.chunks.add(new byte[0]);SynthesisCallback b=new SynthesisCallback(shortW);run(shortW,b);chk(b.starts==1&&b.startRemaining==0&&b.bytes==48000&&b.doneCount==1);System.out.println("PASS short: starts as soon as complete, does not wait on fixed duration");
  Work stopW=new Work();stopW.stopped=true;SynthesisCallback c=new SynthesisCallback(stopW);run(stopW,c);chk(c.starts==0&&c.bytes==0);System.out.println("PASS cancel: no audio after cancellation");
  Work failW=new Work();failW.failed=true;failW.chunks.add(new byte[0]);SynthesisCallback d=new SynthesisCallback(failW);run(failW,d);chk(d.starts==0&&d.errors==1);System.out.println("PASS error before playback");
 }
}
