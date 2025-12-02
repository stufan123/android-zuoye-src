package com.example.qqclone.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.content.FileProvider;

import com.example.qqclone.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class FileDownloadService extends Service {
    private static final String TAG = "FileDownloadService";
    private static final String CHANNEL_ID = "file_download_channel";
    private static final int NOTIFICATION_ID = 1001;

    public static final String EXTRA_DOWNLOAD_URL = "download_url";
    public static final String EXTRA_FILE_NAME = "file_name";

    private NotificationManager notificationManager;
    private boolean isDownloading = false;

    @Override
    public void onCreate() {
        super.onCreate();
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && !isDownloading) {
            String downloadUrl = intent.getStringExtra(EXTRA_DOWNLOAD_URL);
            String fileName = intent.getStringExtra(EXTRA_FILE_NAME);

            if (downloadUrl != null && fileName != null) {
                startForeground(NOTIFICATION_ID, createNotification("开始下载 " + fileName, 0));
                isDownloading = true;
                downloadFile(downloadUrl, fileName);
            }
        }

        return START_NOT_STICKY;
    }

    private void downloadFile(String downloadUrl, String fileName) {
        new Thread(() -> {
            FileOutputStream outputStream = null;
            InputStream inputStream = null;
            HttpURLConnection connection = null;

            try {
                URL url = new URL(downloadUrl);
                connection = (HttpURLConnection) url.openConnection();
                connection.connect();

                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    updateNotification("下载失败", 0, true);
                    return;
                }

                int fileLength = connection.getContentLength();
                inputStream = connection.getInputStream();

                // 创建下载目录
                File downloadDir = new File(getExternalFilesDir(null), "downloads");
                if (!downloadDir.exists()) {
                    downloadDir.mkdirs();
                }

                File outputFile = new File(downloadDir, fileName);
                outputStream = new FileOutputStream(outputFile);

                byte[] buffer = new byte[8192];
                int bytesRead;
                long totalBytesRead = 0;

                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                    totalBytesRead += bytesRead;

                    // 更新进度
                    if (fileLength > 0) {
                        int progress = (int) ((totalBytesRead * 100) / fileLength);
                        updateNotification("下载中 " + fileName, progress, false);
                    }
                }

                outputStream.flush();

                // 下载完成，打开文件
                updateNotification("下载完成 " + fileName, 100, true);
                openDownloadedFile(outputFile);

            } catch (Exception e) {
                Log.e(TAG, "下载文件失败", e);
                updateNotification("下载失败", 0, true);
            } finally {
                try {
                    if (outputStream != null) outputStream.close();
                    if (inputStream != null) inputStream.close();
                    if (connection != null) connection.disconnect();
                } catch (IOException e) {
                    Log.e(TAG, "关闭流失败", e);
                }
                isDownloading = false;
                stopForeground(true);
            }
        }).start();
    }

    private void openDownloadedFile(File file) {
        try {
            Uri fileUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(fileUri, getMimeType(file.getName()));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                    .setContentTitle("下载完成")
                    .setContentText(file.getName())
                    .setSmallIcon(R.drawable.ic_file)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build();

            notificationManager.notify(NOTIFICATION_ID + 1, notification);

        } catch (Exception e) {
            Log.e(TAG, "打开下载文件失败", e);
        }
    }

    private void updateNotification(String text, int progress, boolean completed) {
        Notification notification = createNotification(text, progress);
        notificationManager.notify(NOTIFICATION_ID, notification);
    }

    private Notification createNotification(String text, int progress) {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("文件下载")
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_file)
                .setProgress(100, progress, progress == 0 && !text.contains("失败"))
                .setOngoing(!text.contains("完成") && !text.contains("失败"))
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "文件下载",
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("显示文件下载进度");
            notificationManager.createNotificationChannel(channel);
        }
    }

    private String getMimeType(String fileName) {
        String extension = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
        switch (extension) {
            case "pdf": return "application/pdf";
            case "doc": return "application/msword";
            case "docx": return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls": return "application/vnd.ms-excel";
            case "xlsx": return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "txt": return "text/plain";
            case "zip": return "application/zip";
            default: return "*/*";
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
