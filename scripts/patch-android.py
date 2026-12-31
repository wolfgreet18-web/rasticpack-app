# Copies native sources/resources into the generated Capacitor Android project and patches manifest + app label.
import re, shutil, os
app = 'android/app/src/main'
shutil.copytree('native/java', f'{app}/java', dirs_exist_ok=True)
shutil.copytree('native/res', f'{app}/res', dirs_exist_ok=True)

if os.environ.get('RP_DIVAR','0')=='code':
    for f in [f'{app}/res/xml/divar_accessibility.xml', f'{app}/res/values/rp_divar_strings.xml']:
        if os.path.exists(f): os.remove(f)
elif os.environ.get('RP_DIVAR','0')!='1':
    for f in [f'{app}/java/ir/rasticpack/app/DivarAutoPlugin.java', f'{app}/java/ir/rasticpack/app/DivarAccessibilityService.java',
              f'{app}/res/xml/divar_accessibility.xml', f'{app}/res/values/rp_divar_strings.xml']:
        if os.path.exists(f): os.remove(f)
    ma = f'{app}/java/ir/rasticpack/app/MainActivity.java'
    t = open(ma, encoding='utf-8').read().replace('        registerPlugin(DivarAutoPlugin.class);\n', '')
    open(ma, 'w', encoding='utf-8').write(t)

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
SMS_ON = os.environ.get('RP_SMS','1')=='1'
if SMS_ON:
  recv += '''
        <receiver android:name=".SmsReceiver" android:exported="true" android:permission="android.permission.BROADCAST_SMS">
            <intent-filter><action android:name="android.provider.Telephony.SMS_RECEIVED" /></intent-filter>
        </receiver>'''
if SMS_ON:
  recv += '''
        <service android:name=".UsdJobService" android:exported="false" android:permission="android.permission.BIND_JOB_SERVICE" />'''
if os.environ.get('RP_DIVAR_SERVICE')=='1':
    recv += '''
            <service android:name=".DivarAccessibilityService" android:exported="true" android:label="@string/rp_divar_label" android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE">
                <intent-filter><action android:name="android.accessibilityservice.AccessibilityService" /></intent-filter>
                <meta-data android:name="android.accessibilityservice" android:resource="@xml/divar_accessibility" />
            </service>'''
recv += '''
        <provider android:name=".RpFileProvider" android:authorities="${applicationId}.rpshare" android:exported="false" android:grantUriPermissions="true">
            <meta-data android:name="android.support.FILE_PROVIDER_PATHS" android:resource="@xml/rp_share_paths" />
        </provider>'''
recv += '''
        <activity android:name=".CopyActivity" android:exported="false" android:excludeFromRecents="true" android:taskAffinity="" android:theme="@android:style/Theme.Translucent.NoTitleBar" />
'''
# SMS / call log / contacts are read-only; the app opens the SMS app with a ready draft and never sends silently,
# so SEND_SMS is deliberately NOT requested.
perm = ''.join(f'\n    <uses-permission android:name="android.permission.{x}" />' for x in
    ['READ_SMS','RECEIVE_SMS','READ_CALL_LOG','READ_CONTACTS','POST_NOTIFICATIONS'])
perm += '\n    <queries><package android:name="ir.divar" /><package android:name="ir.resaneh1.iptv" /><intent><action android:name="android.intent.action.VIEW" /><data android:scheme="https" /></intent></queries>'
if not SMS_ON: perm = ''
if perm: m = m.replace('<application', perm.strip('\n') + '\n    <application', 1)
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
