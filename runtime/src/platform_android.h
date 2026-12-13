// Shared between the Android platform files (platform_android*.cpp).
#pragma once

#include <android/input.h>
#include <android/native_window.h>
#include <android_native_app_glue.h>

namespace nx::plat {

ANativeWindow* android_window();                   // platform_android.cpp: the current window, or null
android_app* android_app_ptr();                    // platform_android.cpp: the NativeActivity glue struct
int32_t on_input(android_app*, AInputEvent* e);    // platform_android_input.cpp: the glue's input callback
// platform_android.cpp: the input device the player's buttons and sticks came from (rumble goes to its motors when it
// is an external controller that has some).
void note_controller(int32_t device_id);

}  // namespace nx::plat
