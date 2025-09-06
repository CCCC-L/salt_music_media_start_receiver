package com.cc.salt_music_media_start_receiver.hook;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.KeyEvent;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * @author cong
 * @date 2025/9/6
 */
public class MainHook implements IXposedHookLoadPackage {

  @Override
  public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
    String packageName = lpparam.packageName;
    if (packageName.equals("com.salt.music") || packageName.equals("com.kugou.android")) {
      XposedHelpers.findAndHookMethod("com.salt.music.service.MediaButtonIntentReceiver",
          lpparam.classLoader, "onReceive", "android.content.Context", "android.content.Intent",
          new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
              Context context = (Context) param.args[0];
              Intent intent = (Intent) param.args[1];

              // 只处理媒体按键
              if (!Intent.ACTION_MEDIA_BUTTON.equals(intent.getAction())) {
                return;
              }

              KeyEvent keyEvent = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent.class);
              if (keyEvent == null) {
                return;
              }

              // 只处理按下
              if (keyEvent.getAction() == KeyEvent.ACTION_UP) {
                return;
              }

              // 只处理播放
              if (KeyEvent.KEYCODE_MEDIA_PLAY != keyEvent.getKeyCode()) {
                return;
              }

              // 启动服务
              sendIntent(context, packageName);

              new Thread(() -> {
                try {
                  Thread.sleep(500);
                  // 调用播放函数
                  playMusic(lpparam.classLoader);
                } catch (InterruptedException e) {
                  throw new RuntimeException(e);
                }
              }).start();


              // 不再执行原来的方法
              param.setResult(null);
            }
          });

      XposedBridge.log("hook salt music package: " + packageName);
    }

  }

  private static void playMusic(ClassLoader classLoader) {
    Class<?> musicControllerClass = XposedHelpers.findClass("com.salt.music.service.MusicController", classLoader);
    Object o71 = XposedHelpers.getStaticObjectField(musicControllerClass, "އ");
    XposedHelpers.callMethod(o71, "ԭ");
  }

  private void sendIntent(Context context, String packageName) {
    Intent in = new Intent();
    in.setComponent(new ComponentName(packageName, "com.salt.music.service.MusicService"));
    context.startForegroundService(in);
  }
}
