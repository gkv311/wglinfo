/**
 * Copyright © Kirill Gavrilov, 2026
 *
 * This code is licensed under MIT license (see LICENSE.txt for details).
 */
package com.sview.wglinfo;

import android.app.Activity;
import android.graphics.Typeface;
import android.text.method.ScrollingMovementMethod;
import android.widget.TextView;
import android.os.Bundle;

/**
 * wglinfo Android launcher.
 * Runs the info tool and shows the report as a scrollable text.
 */
public class WglInfoActivity extends Activity {

    @Override
    public void onCreate(Bundle theSavedInstanceState) {
        super.onCreate(theSavedInstanceState);

        myTextView = new TextView(this);
        myTextView.setMovementMethod(new ScrollingMovementMethod());
        myTextView.setTypeface(Typeface.MONOSPACE);
        myTextView.setText("wglinfo loading...");
        setContentView(myTextView);

        StringBuilder anErrors = new StringBuilder();
        if (!loadNatives(anErrors)) {
            // native library is unavailable - show error message (like sView CrashReportActivity)
            myTextView.setText("wglinfo failure:\n" + anErrors);
            return;
        }

        // the tool takes a while - collect the report in background thread
        new Thread(new Runnable() { public void run() {
            final String aReport = runInfo();
            runOnUiThread(new Runnable() { public void run() {
                myTextView.setText(aReport);
            }});
        }}).start();
    }

    /**
     * Auxiliary method to load native libraries.
     */
    private boolean loadNatives(StringBuilder theErrors) {
        // load C++ runtime first (when the shared STL is packaged into apk)
        try {
            System.loadLibrary("c++_shared");
        } catch(java.lang.UnsatisfiedLinkError theError) {
        } catch(SecurityException theError) {
        }
        try {
            System.loadLibrary("wglinfo");
            return true;
        } catch(java.lang.UnsatisfiedLinkError theError) {
            theErrors.append("Error: native library \"wglinfo\" is unavailable:\n  " + theError.getMessage() + "\n");
            return false;
        } catch(SecurityException theError) {
            theErrors.append("Error: native library \"wglinfo\" can not be loaded for security reasons:\n  " + theError.getMessage() + "\n");
            return false;
        }
    }

    /**
     * Native implementation running the info tool
     * and returning stdout/stderr output as a string.
     */
    private static native String runInfo();

    private TextView myTextView;

}
