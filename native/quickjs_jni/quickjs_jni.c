#include <jni.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include "quickjs.h"

typedef struct {
    JSRuntime *rt;
    JSContext *ctx;
    int64_t deadline_ms;
} MeshCtx;

static int64_t now_ms(void) {
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (int64_t)ts.tv_sec * 1000 + (int64_t)(ts.tv_nsec / 1000000);
}

static int guard(JSRuntime *rt, void *opaque) {
    MeshCtx *c = (MeshCtx *)opaque;
    if (c->deadline_ms > 0 && now_ms() > c->deadline_ms) return 1;
    return 0;
}

static const char *BOOTSTRAP =
    "globalThis.__mesh_call=function(fn,argsJson){"
    "var f=globalThis[fn];"
    "if(typeof f!=='function')return JSON.stringify({ok:false,error:'no function: '+fn});"
    "try{var a=argsJson?JSON.parse(argsJson):{};var r=f(a);"
    "return JSON.stringify({ok:true,value:r===undefined?null:r});}"
    "catch(e){return JSON.stringify({ok:false,error:String((e&&e.message)||e)});}};";

static void dispose_ctx(MeshCtx *c) {
    if (!c) return;
    if (c->ctx) JS_FreeContext(c->ctx);
    if (c->rt) JS_FreeRuntime(c->rt);
    free(c);
}

static char *copy_string(const char *s) {
    if (!s) return NULL;
    size_t n = strlen(s);
    char *r = (char *)malloc(n + 1);
    if (r) memcpy(r, s, n + 1);
    return r;
}

JNIEXPORT jlong JNICALL
Java_ru_ratcraft_meshyou_plugin_QuickJsBridge_nativeCreate(
    JNIEnv *env, jobject thiz, jstring entry, jlong memory_limit) {
    const char *entry_str = (*env)->GetStringUTFChars(env, entry, NULL);
    if (!entry_str) return 0;

    MeshCtx *c = (MeshCtx *)calloc(1, sizeof(MeshCtx));
    if (!c) {
        (*env)->ReleaseStringUTFChars(env, entry, entry_str);
        return 0;
    }
    c->rt = JS_NewRuntime();
    if (!c->rt) {
        (*env)->ReleaseStringUTFChars(env, entry, entry_str);
        dispose_ctx(c);
        return 0;
    }
    JS_SetMemoryLimit(c->rt, (size_t)memory_limit);
    JS_SetMaxStackSize(c->rt, 512 * 1024);
    JS_SetInterruptHandler(c->rt, guard, c);
    c->ctx = JS_NewContext(c->rt);
    if (!c->ctx) {
        (*env)->ReleaseStringUTFChars(env, entry, entry_str);
        dispose_ctx(c);
        return 0;
    }

    JSValue boot = JS_Eval(c->ctx, BOOTSTRAP, strlen(BOOTSTRAP), "<bootstrap>", JS_EVAL_TYPE_GLOBAL);
    if (JS_IsException(boot)) {
        (*env)->ReleaseStringUTFChars(env, entry, entry_str);
        dispose_ctx(c);
        return 0;
    }
    JS_FreeValue(c->ctx, boot);

    c->deadline_ms = now_ms() + 3000;
    JSValue started = JS_Eval(c->ctx, entry_str, strlen(entry_str), "main.js", JS_EVAL_TYPE_GLOBAL);
    c->deadline_ms = 0;
    (*env)->ReleaseStringUTFChars(env, entry, entry_str);
    if (JS_IsException(started)) {
        JSValue ex = JS_GetException(c->ctx);
        JS_FreeValue(c->ctx, ex);
        dispose_ctx(c);
        return 0;
    }
    JS_FreeValue(c->ctx, started);
    return (jlong)(intptr_t)c;
}

JNIEXPORT jstring JNICALL
Java_ru_ratcraft_meshyou_plugin_QuickJsBridge_nativeCall(
    JNIEnv *env, jobject thiz, jlong handle, jstring fn, jstring args, jlong timeout_ms) {
    MeshCtx *c = (MeshCtx *)(intptr_t)handle;
    if (!c || !c->ctx) return (*env)->NewStringUTF(env, "E:no context");

    const char *fn_str = (*env)->GetStringUTFChars(env, fn, NULL);
    const char *args_str = (*env)->GetStringUTFChars(env, args, NULL);
    if (!fn_str) fn_str = "";
    if (!args_str) args_str = "{}";

    char *out = NULL;
    c->deadline_ms = now_ms() + timeout_ms;
    JSValue global = JS_GetGlobalObject(c->ctx);
    JSValue callback = JS_GetPropertyStr(c->ctx, global, "__mesh_call");
    if (!JS_IsFunction(c->ctx, callback)) {
        out = copy_string("E:runtime not initialised");
    } else {
        JSValue argv[2];
        argv[0] = JS_NewString(c->ctx, fn_str);
        argv[1] = JS_NewString(c->ctx, args_str);
        JSValue result = JS_Call(c->ctx, callback, JS_UNDEFINED, 2, argv);
        if (JS_IsException(result)) {
            JSValue ex = JS_GetException(c->ctx);
            const char *msg = JS_ToCString(c->ctx, ex);
            out = copy_string(msg ? msg : "unknown error");
            if (out) {
                size_t n = strlen(out) + 3;
                char *tmp = (char *)malloc(n);
                if (tmp) {
                    snprintf(tmp, n, "E:%s", out);
                    free(out);
                    out = tmp;
                }
            }
            JS_FreeCString(c->ctx, msg);
            JS_FreeValue(c->ctx, ex);
        } else {
            const char *text = JS_ToCString(c->ctx, result);
            out = copy_string(text ? text : "");
            JS_FreeCString(c->ctx, text);
            JS_FreeValue(c->ctx, result);
        }
    }
    c->deadline_ms = 0;
    JS_FreeValue(c->ctx, callback);
    JS_FreeValue(c->ctx, global);
    (*env)->ReleaseStringUTFChars(env, fn, fn_str);
    (*env)->ReleaseStringUTFChars(env, args, args_str);

    jstring ret = (*env)->NewStringUTF(env, out ? out : "E:no result");
    free(out);
    return ret;
}

JNIEXPORT void JNICALL
Java_ru_ratcraft_meshyou_plugin_QuickJsBridge_nativeFree(JNIEnv *env, jobject thiz, jlong handle) {
    dispose_ctx((MeshCtx *)(intptr_t)handle);
}

JNIEXPORT jstring JNICALL
Java_ru_ratcraft_meshyou_plugin_QuickJsBridge_nativeEval(
    JNIEnv *env, jobject thiz, jlong handle, jstring script, jlong timeout_ms) {
    MeshCtx *c = (MeshCtx *)(intptr_t)handle;
    if (!c || !c->ctx) return (*env)->NewStringUTF(env, "E:no context");
    const char *src = (*env)->GetStringUTFChars(env, script, NULL);
    if (!src) return (*env)->NewStringUTF(env, "E:bad script");

    c->deadline_ms = now_ms() + timeout_ms;
    JSValue value = JS_Eval(c->ctx, src, strlen(src), "<plugin>", JS_EVAL_TYPE_GLOBAL);
    c->deadline_ms = 0;
    (*env)->ReleaseStringUTFChars(env, script, src);

    char *out = NULL;
    if (JS_IsException(value)) {
        JSValue ex = JS_GetException(c->ctx);
        const char *msg = JS_ToCString(c->ctx, ex);
        out = copy_string(msg ? msg : "error");
        if (out) {
            size_t n = strlen(out) + 3;
            char *tmp = (char *)malloc(n);
            if (tmp) { snprintf(tmp, n, "E:%s", out); free(out); out = tmp; }
        }
        JS_FreeCString(c->ctx, msg);
        JS_FreeValue(c->ctx, ex);
    } else {
        const char *text = JS_ToCString(c->ctx, value);
        out = copy_string(text ? text : "");
        JS_FreeCString(c->ctx, text);
        JS_FreeValue(c->ctx, value);
    }
    jstring ret = (*env)->NewStringUTF(env, out ? out : "E:no result");
    free(out);
    return ret;
}