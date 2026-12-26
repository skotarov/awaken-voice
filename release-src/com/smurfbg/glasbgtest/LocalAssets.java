package com.smurfbg.glasbgtest;
import android.content.res.AssetManager;
import android.util.Log;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.*;
final class LocalAssets implements AutoCloseable {
 private final ServerSocket server;
 private final AssetManager assets;
 private final String prefix="/"+UUID.randomUUID().toString()+"/";
 private final ExecutorService pool=Executors.newFixedThreadPool(5);
 LocalAssets(AssetManager assets) throws IOException {
  this.assets=assets;
  server=new ServerSocket();server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"),0));
  new Thread(()->{while(!server.isClosed()){try{Socket s=server.accept();pool.execute(()->serve(s));}catch(Exception e){if(!server.isClosed())Log.w("GlasBG","local server",e);}}},"GlasBG-local").start();
 }
 String base(){return "http://127.0.0.1:"+server.getLocalPort()+prefix;}
 private static String mime(String p){if(p.endsWith(".html"))return "text/html; charset=utf-8";if(p.endsWith(".js")||p.endsWith(".mjs"))return "text/javascript";if(p.endsWith(".json"))return "application/json";if(p.endsWith(".wasm"))return "application/wasm";return "application/octet-stream";}
 private void serve(Socket s){
  try(Socket client=s){client.setSoTimeout(10000);BufferedReader r=new BufferedReader(new InputStreamReader(client.getInputStream(),StandardCharsets.US_ASCII));String first=r.readLine();if(first==null)return;String line;int headers=0;while((line=r.readLine())!=null&&!line.isEmpty()&&++headers<64){}String[] q=first.split(" ");OutputStream o=client.getOutputStream();if(q.length!=3||!q[0].equals("GET")||!q[1].startsWith(prefix)){o.write("HTTP/1.1 404 Not Found\r\nConnection: close\r\nContent-Length: 0\r\n\r\n".getBytes(StandardCharsets.US_ASCII));return;}
  String p=q[1].substring(prefix.length()).split("\\?",2)[0];if(p.contains("..")||p.contains("%")||p.startsWith("/")||p.contains("\\")){o.write("HTTP/1.1 404 Not Found\r\nConnection: close\r\nContent-Length: 0\r\n\r\n".getBytes(StandardCharsets.US_ASCII));return;}
  InputStream a;try{a=assets.open(p,AssetManager.ACCESS_STREAMING);}catch(IOException e){o.write("HTTP/1.1 404 Not Found\r\nConnection: close\r\nContent-Length: 0\r\n\r\n".getBytes(StandardCharsets.US_ASCII));return;}
  try(InputStream f=a){int len=f.available();String header="HTTP/1.1 200 OK\r\nContent-Type: "+mime(p)+"\r\nContent-Length: "+len+"\r\nConnection: close\r\nCache-Control: no-store\r\nCross-Origin-Resource-Policy: same-origin\r\n\r\n";o.write(header.getBytes(StandardCharsets.US_ASCII));byte[] buf=new byte[32768];int n;while((n=f.read(buf))!=-1)o.write(buf,0,n);o.flush();}
  }catch(Exception e){Log.d("GlasBG","asset request closed",e);}
 }
 @Override public void close(){try{server.close();}catch(IOException ignored){}pool.shutdownNow();}
}
