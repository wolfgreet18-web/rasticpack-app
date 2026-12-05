# Copies native sources/resources into the generated Capacitor Android project and patches manifest + app label.
import re, shutil, os
app = 'android/app/src/main'
shutil.copytree('native/java', f'{app}/java', dirs_exist_ok=True)
shutil.copytree('native/res', f'{app}/res', dirs_exist_ok=True)

mp = f'{app}/AndroidManifest.xml'
m = open(mp, encoding='utf-8').read()
recv = ''
for cls, label in [('CardWidgetProvider', 'کپی شماره کارت'), ('AddrWidgetProvider', 'کپی آدرس'), ('QuickWidgetProvider', 'قیمت سریع')]:
    info = {'CardWidgetProvider':'rp_widget_card_info','AddrWidgetProvider':'rp_widget_addr_info'}.get(cls,'rp_widget_info')
    recv += f'''
        <receiver android:name=".{cls}" android:exported="false" android:label="{label}">
            <intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE" /></intent-filter>
            <meta-data android:name="android.appwidget.provider" android:resource="@xml/{info}" />
        </receiver>'''
recv += '''
        <activity android:name=".CopyActivity" android:exported="false" android:excludeFromRecents="true" android:taskAffinity="" android:theme="@android:style/Theme.Translucent.NoTitleBar" />
'''
assert '</application>' in m
m = m.replace('</application>', recv + '    </application>', 1)
open(mp, 'w', encoding='utf-8').write(m)

# app label under the launcher icon: invisible (zero-width space)
sp = f'{app}/res/values/strings.xml'
s = open(sp, encoding='utf-8').read()
s = re.sub(r'(<string name="app_name">).*?(</string>)', r'\g<1>&#8203;\g<2>', s)
s = re.sub(r'(<string name="title_activity_main">).*?(</string>)', r'\g<1>&#8203;\g<2>', s)
open(sp, 'w', encoding='utf-8').write(s)
print('android patched')
