package com.winlator;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * Tyranor compatibility bridge: forward the launch intent without keeping a UI task.
 *
 * Some Windows games (e.g. Apeiria) exit immediately when the launch originates from
 * the Tyranor package. Starting ExternalLaunchActivity from Winlator itself keeps
 * the external launch protocol and all extras unchanged.
 */
public class TyranorBridgeActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent launch = new Intent(getIntent());
        launch.setClass(this, ExternalLaunchActivity.class);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        startActivity(launch);
        finish();
    }
}
