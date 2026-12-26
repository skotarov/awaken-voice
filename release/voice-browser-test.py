from http.server import SimpleHTTPRequestHandler,ThreadingHTTPServer
import threading,functools,os
from playwright.sync_api import sync_playwright
root=os.path.abspath('assets')
class Handler(SimpleHTTPRequestHandler):
    def end_headers(self):
        self.send_header('Cross-Origin-Opener-Policy','same-origin')
        self.send_header('Cross-Origin-Embedder-Policy','require-corp')
        super().end_headers()
    def log_message(self,*a): pass
server=ThreadingHTTPServer(('127.0.0.1',0),functools.partial(Handler,directory=root))
threading.Thread(target=server.serve_forever,daemon=True).start()
with sync_playwright() as p:
    browser=p.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH','/usr/bin/chromium'),args=['--no-sandbox'])
    page=browser.new_page()
    errors=[]
    page.on('pageerror',lambda e: errors.append(str(e)))
    page.add_init_script('window.stats={ready:false,bytes:0,peak:0,done:false,error:null};window.AndroidBridge={status(x){},ready(){stats.ready=true},chunk(id,data){const bin=atob(data);stats.bytes+=bin.length;for(let i=0;i<bin.length;i+=2){let v=bin.charCodeAt(i)|(bin.charCodeAt(i+1)<<8);if(v>32767)v-=65536;stats.peak=Math.max(stats.peak,Math.abs(v))}},finished(){stats.done=true},failed(id,msg){stats.error=msg}}')
    page.goto(f'http://127.0.0.1:{server.server_port}/index.html')
    page.wait_for_function('stats.ready || stats.error',timeout=90000)
    assert page.evaluate('stats.ready'),page.evaluate('stats')
    for t in ['Здравейте! Добре дошли. Приятно слушане.','Приложението Travel to Awaken използва Bluetooth и Android Auto.']:
        page.evaluate('''t=>{stats.bytes=0;stats.peak=0;stats.done=false;stats.error=null;window.runSpeech(1,t,"woman2",1)}''',t)
        page.wait_for_function('stats.done || stats.error',timeout=90000)
        s=page.evaluate('stats')
        assert s['done'] and s['bytes']>48000 and s['peak']>100 and not s['error'],s
        print(t, round(s['bytes']/48000,2),'seconds PCM, peak',s['peak'])
    assert not errors,errors
    browser.close()
server.shutdown()
