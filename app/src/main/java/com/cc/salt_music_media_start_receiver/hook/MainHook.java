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
              XposedBridge.log("hook music method: " + param.method.getName());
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
                  // 等一些时间，不然Color15控制中心不会更新状态图标
                  Thread.sleep(500);
                  sendIntent(context, packageName);
                } catch (InterruptedException e) {
                  throw new RuntimeException(e);
                }
              }).start();

              // 不再执行原来的方法
              param.setResult(null);
            }
          });
    }

  }

  private void sendIntent(Context context, String packageName) {
    Intent in = new Intent();
    in.setComponent(new ComponentName(packageName, "com.salt.music.service.MusicService"));
    in.setAction("com.salt.music.play_or_pause");
    context.startForegroundService(in);
  }
}
