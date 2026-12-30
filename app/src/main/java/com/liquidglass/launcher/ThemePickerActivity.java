package com.liquidglass.launcher;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * Shortcut activity that launches MainActivity directly into the Liquid Glass Theme Studio.
 */
public class ThemePickerActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_OPEN_THEMES, true);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}
