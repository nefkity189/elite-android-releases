import re
import zipfile
from loguru import logger
from androguard.core.dex import DEX

logger.remove()
with zipfile.ZipFile('work/hryfine.apk') as apk:
    for name in apk.namelist():
        if not re.fullmatch(r'classes\d*\.dex', name):
            continue
        dex = DEX(apk.read(name))
        hits = [s for s in dex.get_strings() if re.search(r'6e4000|0000180d|00002a37|TF2|heart.*(parse|notify|data)|parse.*heart', s, re.I)]
        if hits:
            print(name, '\n'.join(hits[:100]), flush=True)
        for cls in dex.get_classes():
            if re.search(r'(ble|bluetooth|protocol|device|command|heart)', cls.get_name(), re.I) and not cls.get_name().startswith(('Landroid', 'Lcom/google', 'Lkotlin', 'Lio/reactivex')):
                print('CLASS', name, cls.get_name(), flush=True)
