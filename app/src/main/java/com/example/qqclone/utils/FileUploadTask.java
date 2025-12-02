package com.example.qqclone.utils;

import android.content.Context;
import android.net.Uri;
import android.os.AsyncTask;
import android.util.Log;

import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class FileUploadTask extends AsyncTask<Void, Integer, String> {
    private static final String TAG = "FileUploadTask";
    // 注意：这是一个示例URL，实际使用时需要替换为真实的服务器地址
    private static final String UPLOAD_URL = "http://httpbin.org/post"; // 使用httpbin.org作为测试服务器

    private Context context;
    private Uri fileUri;
    private String fileName;
    private UploadCallback callback;
    private boolean simulateUpload = true; // 模拟上传模式，用于测试

    public interface UploadCallback {
        void onProgress(int progress);
        void onSuccess(String fileUrl);
        void onError(String error);
    }

    public FileUploadTask(Context context, Uri fileUri, String fileName, UploadCallback callback) {
        this.context = context;
        this.fileUri = fileUri;
        this.fileName = fileName;
        this.callback = callback;
    }

    @Override
    protected String doInBackground(Void... voids) {
        // 模拟上传模式 - 直接返回成功
        if (simulateUpload) {
            try {
                // 模拟上传过程
                Thread.sleep(2000); // 模拟2秒上传时间
                publishProgress(100);
                return "http://example.com/files/" + fileName; // 返回模拟的文件URL
            } catch (InterruptedException e) {
                return null;
            }
        }

        HttpURLConnection connection = null;
        DataOutputStream outputStream = null;
        InputStream inputStream = null;

        try {
            URL url = new URL(UPLOAD_URL);
            connection = (HttpURLConnection) url.openConnection();
            connection.setDoOutput(true);
            connection.setDoInput(true);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + "----FormBoundary7MA4YWxkTrZu0gW");
            connection.setUseCaches(false);

            // 获取文件输入流
            inputStream = context.getContentResolver().openInputStream(fileUri);
            if (inputStream == null) {
                throw new IOException("无法读取文件");
            }

            outputStream = new DataOutputStream(connection.getOutputStream());

            // 写入multipart数据
            String boundary = "----FormBoundary7MA4YWxkTrZu0gW";
            String lineEnd = "\r\n";

            outputStream.writeBytes("--" + boundary + lineEnd);
            outputStream.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"" + lineEnd);
            outputStream.writeBytes("Content-Type: application/octet-stream" + lineEnd);
            outputStream.writeBytes(lineEnd);

            // 读取文件并写入输出流
            byte[] buffer = new byte[8192];
            int bytesRead;
            long uploadedBytes = 0;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
                uploadedBytes += bytesRead;

                // 更新进度（由于无法获取确切大小，这里显示一个指示器）
                publishProgress(-1); // -1表示正在上传但无法显示具体进度
            }

            outputStream.writeBytes(lineEnd);
            outputStream.writeBytes("--" + boundary + "--" + lineEnd);

            // 获取服务器响应
            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                InputStream responseStream = connection.getInputStream();
                StringBuilder response = new StringBuilder();
                byte[] responseBuffer = new byte[1024];
                int responseBytes;
                while ((responseBytes = responseStream.read(responseBuffer)) != -1) {
                    response.append(new String(responseBuffer, 0, responseBytes));
                }
                return response.toString();
            } else {
                throw new IOException("服务器响应错误: " + responseCode);
            }

        } catch (Exception e) {
            Log.e(TAG, "上传文件失败", e);
            return null;
        } finally {
            try {
                if (outputStream != null) outputStream.close();
                if (inputStream != null) inputStream.close();
                if (connection != null) connection.disconnect();
            } catch (IOException e) {
                Log.e(TAG, "关闭流失败", e);
            }
        }
    }

    @Override
    protected void onProgressUpdate(Integer... values) {
        if (callback != null) {
            // -1表示正在上传但无法显示具体进度
            callback.onProgress(values[0]);
        }
    }

    @Override
    protected void onPostExecute(String result) {
        if (callback != null) {
            if (result != null) {
                callback.onSuccess(result);
            } else {
                callback.onError("上传失败");
            }
        }
    }
}
