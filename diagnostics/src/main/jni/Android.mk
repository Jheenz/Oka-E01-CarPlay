LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := coorlay_legacy_usb
LOCAL_SRC_FILES := ../../../../legacy-core/src/main/jni/legacy_usb.c
LOCAL_CFLAGS := -Wall -Wextra -Werror
include $(BUILD_SHARED_LIBRARY)
