from pathlib import Path
import json
a=Path('src/main/resources/assets/workshoparms')
for f,source in [('sounds.json','sun-sounds.json'),('lang/ru_ru.json','boss-lang.json'),('lang/en_us.json','boss-lang.json')]:
 p=a/f;o=json.loads(p.read_text());s=json.loads(Path(source).read_text())
 if 'en_us' in f:s=dict(zip(s,['Heavy Assault Trooper','Experimental Robot','Mutant X-09','Reactor Warden','Experimental Commander','Unknown Signal']))
 o.update(s);p.write_text(json.dumps(o,ensure_ascii=False,indent=1)+'\n')
