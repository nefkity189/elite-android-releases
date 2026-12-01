import zipfile
from loguru import logger
from androguard.core.dex import DEX
from androguard.core.analysis.analysis import Analysis
from androguard.decompiler.decompiler import DecompilerDAD
logger.remove()
with zipfile.ZipFile('work/hryfine.apk') as apk:
    dex = DEX(apk.read('classes5.dex'))
analysis = Analysis(dex)
decompiler = DecompilerDAD(dex, analysis)
targets = ('/databaseMoudle/hr/HrUtils;', '/databaseMoudle/hr/DayHrEntity;', '/ble/bean/DevBaseDataUtils;', '/ble/utils/HexUtil;')
with open('work/hryfine-hr-format.txt', 'w', encoding='utf-8') as output:
    for cls in dex.get_classes():
        if not cls.get_name().endswith(targets):
            continue
        output.write('\nCLASS ' + cls.get_name() + '\n')
        for field in cls.get_fields():
            output.write(str(field) + ' VALUE ' + str(field.get_init_value().get_value() if field.get_init_value() else None) + '\n')
        for method in cls.get_methods():
            try:
                output.write(decompiler.get_source_method(method) + '\n')
            except Exception:
                output.write('\nMETHOD ' + method.get_name() + '\n')
                for ins in method.get_instructions():
                    output.write(ins.get_name() + ' ' + ins.get_output() + '\n')
        output.flush()
