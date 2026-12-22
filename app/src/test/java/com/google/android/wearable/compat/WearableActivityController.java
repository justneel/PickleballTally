// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.google.android.wearable.compat;

import android.app.Activity;
import android.os.Bundle;

import java.io.FileDescriptor;
import java.io.PrintWriter;

/**
 * Stands in for the Wear OS system library, which exists only on watches. It has the methods that
 * androidx.wear calls, and never enters ambient mode.
 */
public class WearableActivityController {
    public WearableActivityController(String tag, Activity activity, AmbientCallback callback) {}

    public void onCreate() {}
    public void onResume() {}
    public void onPause() {}
    public void onStop() {}
    public void onDestroy() {}
    public void setAmbientEnabled() {}
    public void setAutoResumeEnabled(boolean enabled) {}
    public void setAmbientOffloadEnabled(boolean enabled) {}
    public void dump(String prefix, FileDescriptor fd, PrintWriter writer, String[] args) {}

    public boolean isAmbient() {
        return false;
    }

    public static class AmbientCallback {
        public void onEnterAmbient(Bundle ambientDetails) {}
        public void onUpdateAmbient() {}
        public void onExitAmbient() {}
        public void onInvalidateAmbientOffload() {}
    }
}
