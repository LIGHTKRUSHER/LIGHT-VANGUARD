<!-- Di atas tag <application> -->
<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />

<!-- Di dalam tag <application> -->
<receiver
    android:name=".service.VanguardCommandReceiver"
    android:exported="false">
    <intent-filter>
        <action android:name="com.lightkrusher.vanguard.UPDATE_OVERLAYS" />
        <action android:name="com.lightkrusher.vanguard.UPDATE_AUDIO_EQ" />
    </intent-filter>
</receiver>

<receiver
    android:name=".service.VanguardBootReceiver"
    android:enabled="true"
    android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.BOOT_COMPLETED" />
    </intent-filter>
</receiver>
  
