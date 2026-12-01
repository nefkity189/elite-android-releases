import zipfile
from loguru import logger
from androguard.core.dex import DEX
logger.remove()
with zipfile.ZipFile('work/hryfine.apk') as apk:
    dex = DEX(apk.read('classes5.dex'))
for cls in dex.get_classes():
    if not cls.get_name().startswith('Lcom/lianhezhuli/'):
        continue
    for m in cls.get_methods():
        instructions = list(m.get_instructions())
        if any('switchHeart(' in i.get_output() for i in instructions):
            print(cls.get_name(), m.get_name())
    if any(t in cls.get_name().lower() for t in ('/hr/', '/heartrate', '/heart_rate')):
        print('HRCLASS', cls.get_name())
