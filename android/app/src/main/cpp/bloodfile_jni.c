#include <jni.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <android/log.h>

#include "bloodfile_core.h"

#define LOG_TAG "bloodfile_jni"
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)

static _Thread_local int t_blood_entered = 0;

static void ensure_blood_thread(void) {
    if (!t_blood_entered) {
        if (blood_thread_enter() != 0) {
            LOGW("blood_thread_enter failed trap=%d %s",
                 blood_last_trap_code(), blood_last_trap_msg());
        }
        t_blood_entered = 1;
    }
}

typedef struct {
    uint64_t handle;
    uint64_t parent_id;
    const char *query;
} json_ctx_t;

static jbyteArray json_to_jbytes(JNIEnv *env, int list_mode, json_ctx_t *ctx) {
    size_t cap = 4096;
    for (int attempt = 0; attempt < 8; attempt++) {
        uint8_t *buf = (uint8_t *)malloc(cap);
        if (!buf) return NULL;
        int64_t n;
        if (list_mode) {
            n = blood_vault_list_children_json(ctx->handle, ctx->parent_id, buf, cap);
        } else {
            n = blood_vault_search(ctx->handle, ctx->parent_id, ctx->query, buf, cap);
        }
        if (n >= 0) {
            jbyteArray arr = (*env)->NewByteArray(env, (jsize)n);
            if (arr) (*env)->SetByteArrayRegion(env, arr, 0, (jsize)n, (const jbyte *)buf);
            free(buf);
            return arr;
        }
        if (n < -1) {
            size_t need = (size_t)(-(n + 1));
            free(buf);
            cap = need + 64;
            continue;
        }
        free(buf);
        LOGW("json call failed n=%lld trap=%d", (long long)n, blood_last_trap_code());
        return NULL;
    }
    return NULL;
}

JNIEXPORT jlong JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_open(JNIEnv *env, jclass clazz, jstring path) {
    ensure_blood_thread();
    const char *cpath = (*env)->GetStringUTFChars(env, path, NULL);
    if (!cpath) return 0;
    uint64_t h = blood_vault_open(cpath);
    (*env)->ReleaseStringUTFChars(env, path, cpath);
    if (h == 0) {
        LOGW("open failed trap=%d %s", blood_last_trap_code(), blood_last_trap_msg());
    }
    return (jlong)h;
}

JNIEXPORT jint JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_close(JNIEnv *env, jclass clazz, jlong handle) {
    ensure_blood_thread();
    return blood_vault_close((uint64_t)handle);
}

JNIEXPORT jlong JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_mkdir(JNIEnv *env, jclass clazz, jlong handle,
                                                                   jlong parent_id, jstring name) {
    ensure_blood_thread();
    const char *cname = (*env)->GetStringUTFChars(env, name, NULL);
    if (!cname) return -3;
    int64_t id = blood_vault_mkdir((uint64_t)handle, (uint64_t)parent_id, cname);
    (*env)->ReleaseStringUTFChars(env, name, cname);
    if (id < 0) LOGW("mkdir trap=%d", blood_last_trap_code());
    return (jlong)id;
}

JNIEXPORT jlong JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_createFile(JNIEnv *env, jclass clazz, jlong handle,
                                                                        jlong parent_id, jstring name) {
    ensure_blood_thread();
    const char *cname = (*env)->GetStringUTFChars(env, name, NULL);
    if (!cname) return -3;
    int64_t id = blood_vault_create_file((uint64_t)handle, (uint64_t)parent_id, cname);
    (*env)->ReleaseStringUTFChars(env, name, cname);
    if (id < 0) LOGW("createFile trap=%d", blood_last_trap_code());
    return (jlong)id;
}

JNIEXPORT jlong JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_importFile(JNIEnv *env, jclass clazz, jlong handle,
                                                                        jlong parent_id, jstring name, jstring src) {
    ensure_blood_thread();
    const char *cname = (*env)->GetStringUTFChars(env, name, NULL);
    const char *csrc = (*env)->GetStringUTFChars(env, src, NULL);
    if (!cname || !csrc) {
        if (cname) (*env)->ReleaseStringUTFChars(env, name, cname);
        if (csrc) (*env)->ReleaseStringUTFChars(env, src, csrc);
        return -3;
    }
    int64_t id = blood_vault_import_file((uint64_t)handle, (uint64_t)parent_id, cname, csrc);
    (*env)->ReleaseStringUTFChars(env, name, cname);
    (*env)->ReleaseStringUTFChars(env, src, csrc);
    if (id < 0) LOGW("importFile trap=%d", blood_last_trap_code());
    return (jlong)id;
}

JNIEXPORT jint JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_exportFile(JNIEnv *env, jclass clazz, jlong handle,
                                                                        jlong entry_id, jstring dst) {
    ensure_blood_thread();
    const char *cdst = (*env)->GetStringUTFChars(env, dst, NULL);
    if (!cdst) return -3;
    int32_t rc = blood_vault_export_file((uint64_t)handle, (uint64_t)entry_id, cdst);
    (*env)->ReleaseStringUTFChars(env, dst, cdst);
    if (rc != 0) LOGW("exportFile trap=%d", blood_last_trap_code());
    return rc;
}

JNIEXPORT jint JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_read(JNIEnv *env, jclass clazz, jlong handle,
                                                                  jlong entry_id, jlong offset,
                                                                  jbyteArray buf, jint buf_len) {
    ensure_blood_thread();
    jbyte *data = (*env)->GetByteArrayElements(env, buf, NULL);
    if (!data) return -3;
    int64_t n = blood_vault_read((uint64_t)handle, (uint64_t)entry_id, (uint64_t)offset,
                                 (uint8_t *)data, (size_t)buf_len);
    (*env)->ReleaseByteArrayElements(env, buf, data, 0);
    if (n < 0) LOGW("read trap=%d", blood_last_trap_code());
    return (jint)n;
}

JNIEXPORT jint JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_write(JNIEnv *env, jclass clazz, jlong handle,
                                                                   jlong entry_id, jlong offset,
                                                                   jbyteArray data, jint data_len) {
    ensure_blood_thread();
    jbyte *bytes = (*env)->GetByteArrayElements(env, data, NULL);
    if (!bytes) return -3;
    int64_t n = blood_vault_write((uint64_t)handle, (uint64_t)entry_id, (uint64_t)offset,
                                  (const uint8_t *)bytes, (size_t)data_len);
    (*env)->ReleaseByteArrayElements(env, data, bytes, JNI_ABORT);
    if (n < 0) LOGW("write trap=%d", blood_last_trap_code());
    return (jint)n;
}

JNIEXPORT jint JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_truncate(JNIEnv *env, jclass clazz, jlong handle,
                                                                      jlong entry_id, jlong new_size) {
    ensure_blood_thread();
    int32_t rc = blood_vault_truncate((uint64_t)handle, (uint64_t)entry_id, (uint64_t)new_size);
    if (rc != 0) LOGW("truncate trap=%d", blood_last_trap_code());
    return rc;
}

JNIEXPORT jint JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_flush(JNIEnv *env, jclass clazz, jlong handle) {
    ensure_blood_thread();
    int32_t rc = blood_vault_flush((uint64_t)handle);
    if (rc != 0) LOGW("flush trap=%d", blood_last_trap_code());
    return rc;
}

JNIEXPORT jint JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_rename(JNIEnv *env, jclass clazz, jlong handle,
                                                                    jlong entry_id, jstring new_name) {
    ensure_blood_thread();
    const char *cname = (*env)->GetStringUTFChars(env, new_name, NULL);
    if (!cname) return -3;
    int32_t rc = blood_vault_rename((uint64_t)handle, (uint64_t)entry_id, cname);
    (*env)->ReleaseStringUTFChars(env, new_name, cname);
    if (rc != 0) LOGW("rename trap=%d", blood_last_trap_code());
    return rc;
}

JNIEXPORT jint JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_delete(JNIEnv *env, jclass clazz, jlong handle,
                                                                    jlong entry_id) {
    ensure_blood_thread();
    int32_t rc = blood_vault_delete((uint64_t)handle, (uint64_t)entry_id);
    if (rc != 0) LOGW("delete trap=%d", blood_last_trap_code());
    return rc;
}

JNIEXPORT jlongArray JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_stat(JNIEnv *env, jclass clazz, jlong handle,
                                                                  jlong entry_id) {
    ensure_blood_thread();
    core_BloodVaultStat st;
    memset(&st, 0, sizeof(st));
    if (blood_vault_stat((uint64_t)handle, (uint64_t)entry_id, &st) != 0) {
        LOGW("stat trap=%d", blood_last_trap_code());
        return NULL;
    }
    jlong fields[9];
    fields[0] = (jlong)st.entry_id;
    fields[1] = (jlong)st.parent_id;
    fields[2] = (jlong)st.is_dir;
    fields[3] = (jlong)st.original_size;
    fields[4] = (jlong)st.stored_size;
    fields[5] = (jlong)st.compressed_chunks;
    fields[6] = (jlong)st.raw_chunks;
    fields[7] = (jlong)st.mtime_secs;
    fields[8] = 0;
    jlongArray arr = (*env)->NewLongArray(env, 8);
    if (arr) (*env)->SetLongArrayRegion(env, arr, 0, 8, fields);
    return arr;
}

JNIEXPORT jlongArray JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_vaultStats(JNIEnv *env, jclass clazz, jlong handle) {
    ensure_blood_thread();
    core_BloodVaultStats st;
    memset(&st, 0, sizeof(st));
    if (blood_vault_stats((uint64_t)handle, &st) != 0) {
        LOGW("vaultStats trap=%d", blood_last_trap_code());
        return NULL;
    }
    jlong fields[7];
    fields[0] = (jlong)st.file_count;
    fields[1] = (jlong)st.dir_count;
    fields[2] = (jlong)st.total_original_bytes;
    fields[3] = (jlong)st.total_stored_bytes;
    fields[4] = (jlong)st.unique_chunks;
    fields[5] = (jlong)st.total_chunk_refs;
    fields[6] = (jlong)st.dedup_saved_bytes;
    jlongArray arr = (*env)->NewLongArray(env, 7);
    if (arr) (*env)->SetLongArrayRegion(env, arr, 0, 7, fields);
    return arr;
}

JNIEXPORT jbyteArray JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_listChildrenJson(JNIEnv *env, jclass clazz, jlong handle,
                                                                              jlong parent_id) {
    ensure_blood_thread();
    json_ctx_t ctx = {.handle = (uint64_t)handle, .parent_id = (uint64_t)parent_id, .query = NULL};
    return json_to_jbytes(env, 1, &ctx);
}

JNIEXPORT jbyteArray JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_blake3File(JNIEnv *env, jclass clazz, jstring path) {
    ensure_blood_thread();
    const char *cpath = (*env)->GetStringUTFChars(env, path, NULL);
    if (!cpath) return NULL;
    uint8_t digest[32];
    int32_t rc = blood_blake3_file((const uint8_t *)cpath, strlen(cpath), digest);
    (*env)->ReleaseStringUTFChars(env, path, cpath);
    if (rc != 0) {
        LOGW("blake3File failed rc=%d trap=%d", rc, blood_last_trap_code());
        return NULL;
    }
    jbyteArray arr = (*env)->NewByteArray(env, 32);
    if (arr) (*env)->SetByteArrayRegion(env, arr, 0, 32, (const jbyte *)digest);
    return arr;
}

JNIEXPORT jbyteArray JNICALL
Java_com_waghitech_bloodfile_nativebridge_BloodVaultNative_searchJson(JNIEnv *env, jclass clazz, jlong handle,
                                                                        jlong parent_id, jstring query) {
    ensure_blood_thread();
    const char *cq = (*env)->GetStringUTFChars(env, query, NULL);
    if (!cq) return NULL;
    json_ctx_t ctx = {.handle = (uint64_t)handle, .parent_id = (uint64_t)parent_id, .query = cq};
    jbyteArray arr = json_to_jbytes(env, 0, &ctx);
    (*env)->ReleaseStringUTFChars(env, query, cq);
    return arr;
}