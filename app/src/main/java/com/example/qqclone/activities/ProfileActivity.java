package com.example.qqclone.activities;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.qqclone.R;
import com.example.qqclone.db.AppDatabase;
import com.example.qqclone.db.User;
import com.example.qqclone.db.UserDao;
import com.example.qqclone.utils.ImageUtil;

public class ProfileActivity extends AppCompatActivity {
    private static final int REQ_IMAGE_PERMISSION = 2001;
    private ImageView ivAvatar;
    private EditText etSignature;
    private Button btnSave;
    private long userId;
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        ivAvatar = findViewById(R.id.iv_avatar);
        etSignature = findViewById(R.id.et_signature);
        btnSave = findViewById(R.id.btn_save);

        userId = getIntent().getLongExtra("userId", -1);
        userDao = AppDatabase.getInstance(this).userDao();
        User u = userDao.findById(userId);
        if (u != null) {
            if (u.avatarUri != null) ivAvatar.setImageURI(Uri.parse(u.avatarUri));
            etSignature.setText(u.signature == null ? "" : u.signature);
        }

        ivAvatar.setOnClickListener(v -> openImagePicker());

        btnSave.setOnClickListener(v -> {
            User uu = userDao.findById(userId);
            if (uu != null) {
                uu.signature = etSignature.getText().toString().trim();
                userDao.update(uu);
                Toast.makeText(this, "保存成功", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null) return;
        if (requestCode == ImageUtil.REQ_PICK_IMAGE) {
            Uri uri = data.getData();
            if (uri != null) {
                // 复制图片到内部存储以确保持久性
                String internalPath = ImageUtil.copyImageToInternalStorage(this, uri);
                if (internalPath != null) {
                    // 加载内部存储的图片
                    ivAvatar.setImageURI(Uri.fromFile(new java.io.File(internalPath)));
                User u = userDao.findById(userId);
                if (u != null) {
                        u.avatarUri = internalPath; // 保存内部文件路径
                    userDao.update(u);
                }
                } else {
                    Toast.makeText(this, "保存图片失败", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private void openImagePicker() {
        if (hasImagePermission()) {
            ImageUtil.pickImage(this);
        } else {
            ActivityCompat.requestPermissions(this, new String[]{getImagePermission()}, REQ_IMAGE_PERMISSION);
        }
    }

    private boolean hasImagePermission() {
        return ContextCompat.checkSelfPermission(this, getImagePermission()) == PackageManager.PERMISSION_GRANTED;
    }

    private String getImagePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return Manifest.permission.READ_MEDIA_IMAGES;
        }
        return Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_IMAGE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                ImageUtil.pickImage(this);
            } else {
                Toast.makeText(this, "未授予读取相册权限，无法选择头像", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
