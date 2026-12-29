import subprocess,re,time,sys,html
def adb(*a,t=60): return subprocess.run(['adb',*a],capture_output=True,timeout=t).stdout.decode('utf8','replace')
def ui():
    for _ in range(4):
        adb('shell','uiautomator','dump','/sdcard/u.xml'); x=adb('shell','cat','/sdcard/u.xml')
        if '<node' in x: return x
        time.sleep(1)
    return ''
def nodes(): 
    out=[]
    for m in re.findall(r'<node[^>]*>',ui()):
        t=html.unescape(re.search(r' text="([^"]*)"',m)[1]) or html.unescape(re.search(r'content-desc="([^"]*)"',m)[1]); b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',m)[1])))
        if t: out.append((t,b))
    return out
def tap(*names,last=False,wait=2):
    n=[x for x in nodes() if any(k==x[0] for k in names)]
    if not n: print('!! not found',names); return False
    t,b=n[-1 if last else 0]; adb('shell','input','tap',str((b[0]+b[2])//2),str((b[1]+b[3])//2)); time.sleep(wait); return True
def show(l): print('==',l,[t for t,_ in nodes()][:40],flush=True)
P='com.abusaeedbd.masjidmode'
for apk in sys.argv[1:]:
    print('######',apk); print(adb('install','-r','-t',apk,t=180) or 'install failed')
    adb('logcat','-c'); adb('shell','monkey','-p',P,'-c','android.intent.category.LAUNCHER','1'); time.sleep(8); show('start')
    tap('শুরু করুন','Get started',wait=3); tap('সেটিংস','Settings',last=True); show('settings')
    for i in range(6):
        if any(t in('আপডেট খুঁজুন','Check for an update') for t,_ in nodes()): break
        adb('shell','input','swipe','500','1500','500','700','400'); time.sleep(1)
    adb('shell','input','swipe','500','1500','500','1000','400'); time.sleep(1)
    tap('আপডেট খুঁজুন','Check for an update',wait=8); show('after check')
    print(adb('shell','dumpsys','package',P)[:0]); print('\n'.join(l for l in adb('logcat','-d').splitlines() if re.search('masjid|System.err|AndroidRuntime|NetworkSecurity',l,re.I))[-5000:])
