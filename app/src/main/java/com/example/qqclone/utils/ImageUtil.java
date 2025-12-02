package com.example.qqclone.utils;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;

import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

public class ImageUtil {
    private static final String TAG = "ImageUtil";

    /**
     * 从URI中获取文件名
     */
    public static String getFileNameFromUri(Context context, Uri uri) {
        String result = null;
        if (uri.getScheme() != null && uri.getScheme().equals("content")) {
            try (android.database.Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(android.provider.MediaStore.MediaColumns.DISPLAY_NAME);
                    if (nameIndex >= 0) {
                        result = cursor.getString(nameIndex);
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Failed to get file name from URI", e);
            }
        }
        if (result == null) {
            result = uri.getLastPathSegment();
        }
        return result;
    }
    public static final int REQ_PICK_IMAGE = 1001;
    public static final int REQ_PICK_VIDEO = 1002;
    public static final int REQ_PICK_FILE = 1003;

    public static void pickImage(Activity activity) {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        activity.startActivityForResult(intent, REQ_PICK_IMAGE);
    }

    public static void pickVideo(Activity activity) {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("video/*");
        activity.startActivityForResult(intent, REQ_PICK_VIDEO);
    }

    public static void pickImage(Fragment fragment) {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        fragment.startActivityForResult(intent, REQ_PICK_IMAGE);
    }

    public static void pickVideo(Fragment fragment) {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("video/*");
        fragment.startActivityForResult(intent, REQ_PICK_VIDEO);
    }

    public static void pickFile(Activity activity) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        activity.startActivityForResult(intent, REQ_PICK_FILE);
    }

    public static void pickFile(Fragment fragment) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        fragment.startActivityForResult(intent, REQ_PICK_FILE);
    }

    /**
     * 将选中的图片复制到应用内部存储，返回持久化的文件路径
     * @param context 上下文
     * @param sourceUri 源URI
     * @return 内部文件路径，如果复制失败返回null
     */
    public static String copyImageToInternalStorage(Context context, Uri sourceUri) {
        return copyFileToInternalStorage(context, sourceUri, "images", "avatar_" + UUID.randomUUID().toString() + ".jpg");
    }

    /**
     * 将文件从外部URI复制到应用的内部存储目录
     * @param context 上下文
     * @param sourceUri 源文件URI
     * @param subDir 子目录名（如"images", "files"等）
     * @return 内部存储文件路径，失败返回null
     */
    public static String copyFileToInternalStorage(Context context, Uri sourceUri, String subDir) {
        // 获取原始文件名
        String originalFileName = getFileNameFromUri(context, sourceUri);
        if (originalFileName == null) {
            originalFileName = "file_" + UUID.randomUUID().toString();
        }
        return copyFileToInternalStorage(context, sourceUri, subDir, originalFileName);
    }

    private static String copyFileToInternalStorage(Context context, Uri sourceUri, String subDir, String fileName) {
        if (sourceUri == null) return null;

        ContentResolver contentResolver = context.getContentResolver();
        try {
            // 创建内部存储目录
            File targetDir = new File(context.getFilesDir(), subDir);
            if (!targetDir.exists()) {
                targetDir.mkdirs();
            }

            File destFile = new File(targetDir, fileName);

            // 复制文件
            try (InputStream inputStream = contentResolver.openInputStream(sourceUri);
                 FileOutputStream outputStream = new FileOutputStream(destFile)) {

                if (inputStream == null) return null;

                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }
                outputStream.flush();

                Log.d(TAG, "Image copied to: " + destFile.getAbsolutePath());
                return destFile.getAbsolutePath();
            }

        } catch (IOException | SecurityException e) {
            Log.e(TAG, "Failed to copy image to internal storage", e);
            return null;
        }
    }

    /**
     * 检查URI是否为内部存储文件路径
     */
    public static boolean isInternalFilePath(String uriString) {
        return uriString != null && !uriString.startsWith("content://");
    }

    /**
     * 为内部存储文件创建安全的content URI
     * @param context 上下文
     * @param filePath 内部文件路径
     * @return content URI，失败返回null
     */
    public static Uri getUriForInternalFile(Context context, String filePath) {
        try {
            File file = new File(filePath);
            return FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
        } catch (Exception e) {
            Log.e(TAG, "Failed to create URI for file: " + filePath, e);
            return null;
        }
    }

    /**
     * 根据文件类型获取MIME类型
     * @param filePath 文件路径
     * @return MIME类型
     */
    public static String getMimeType(String filePath) {
        if (filePath == null) return "*/*";

        String extension = getFileExtension(filePath).toLowerCase();

        switch (extension) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "gif":
                return "image/gif";
            case "bmp":
                return "image/bmp";
            case "webp":
                return "image/webp";
            case "mp4":
                return "video/mp4";
            case "avi":
                return "video/x-msvideo";
            case "mov":
                return "video/quicktime";
            case "wmv":
                return "video/x-ms-wmv";
            case "flv":
                return "video/x-flv";
            case "mkv":
                return "video/x-matroska";
            case "pdf":
                return "application/pdf";
            case "doc":
                return "application/msword";
            case "docx":
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls":
                return "application/vnd.ms-excel";
            case "xlsx":
                return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "ppt":
                return "application/vnd.ms-powerpoint";
            case "pptx":
                return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "txt":
                return "text/plain";
            case "zip":
                return "application/zip";
            case "rar":
                return "application/x-rar-compressed";
            case "mp3":
                return "audio/mpeg";
            case "wav":
                return "audio/wav";
            case "aac":
                return "audio/aac";
            default:
                return "*/*";
        }
    }

    /**
     * 获取文件扩展名
     * @param filePath 文件路径
     * @return 文件扩展名（不含点号）
     */
    private static String getFileExtension(String filePath) {
        if (filePath == null) return "";
        int lastDotIndex = filePath.lastIndexOf('.');
        if (lastDotIndex >= 0 && lastDotIndex < filePath.length() - 1) {
            return filePath.substring(lastDotIndex + 1);
        }
        return "";
    }

    /**
     * 从内部存储加载图片位图
     */
    public static Bitmap loadBitmapFromInternalStorage(String filePath) {
        if (filePath == null || !isInternalFilePath(filePath)) return null;

        try {
            File file = new File(filePath);
            if (file.exists()) {
                return BitmapFactory.decodeFile(filePath);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to load bitmap from internal storage", e);
        }
        return null;
    }
}
