import os
from playwright.sync_api import sync_playwright as S
g='<g transform="translate(54 54) rotate(-35)" fill="#2b1020"><rect x="-14" y="-3.5" width="28" height="7"/><rect x="-22" y="-16" width="9" height="32" rx="3"/><rect x="13" y="-16" width="9" height="32" rx="3"/><rect x="-29" y="-10" width="6" height="20" rx="2.5" fill="#fff"/><rect x="23" y="-10" width="6" height="20" rx="2.5" fill="#fff"/></g>'
with S() as p:
  b=p.chromium.launch()
  for n,k in dict(mdpi=1,hdpi=1.5,xhdpi=2,xxhdpi=3,xxxhdpi=4).items():
    os.makedirs('res/mipmap-'+n,exist_ok=True)
    for f,z,v,bg in(('ic_depan',108,'0 0 108 108',''),('ic_launcher',48,'18 18 72 72','<rect x="20" y="20" width="68" height="68" rx="16" fill="#ff7a59"/>')):
      w=int(z*k);q=b.new_page(viewport=dict(width=w,height=w));q.set_content(f'<body style="margin:0"><svg style="display:block" width="{w}" height="{w}" viewBox="{v}">{bg}{g}</svg>');q.screenshot(path=f'res/mipmap-{n}/{f}.png',omit_background=True);q.close()
