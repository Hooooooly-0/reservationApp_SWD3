package com.example.reservationapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import java.util.HashMap;
import java.util.Map;

public class StartActivity extends AppCompatActivity {

    private DatabaseReference databaseReference;
    private EditText etName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_start);

        // 1. Firebase 참조 초기화, 명시적으로 주소 지정
        databaseReference = FirebaseDatabase.getInstance("https://reservationapplication-kmw-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference();
        etName = findViewById(R.id.et_name);
        Button btnCustomer = findViewById(R.id.btn_customer);
        Button btnOwner = findViewById(R.id.btn_owner);

        // 2. 버튼 이벤트 연결
        btnCustomer.setOnClickListener(v -> saveRoleAndStart(etName.getText().toString(), "customer"));
        btnOwner.setOnClickListener(v -> saveRoleAndStart(etName.getText().toString(), "owner"));
    }

    private void saveRoleAndStart(String name, String role) {
        // 이름이 비어있지 않은지 간단한 체크
        if (name.isEmpty()) {
            etName.setError("이름을 입력하세요");
            return;
        }

        String userId = "user_" + System.currentTimeMillis();

        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("name", name);
        userInfo.put("role", role);

        databaseReference.child("users").child(userId).setValue(userInfo)
                .addOnSuccessListener(aVoid -> {
                    Log.d("StartActivity", "데이터 저장 성공! 화면 전환 시작");
                    // main으로 이동
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.putExtra("userId", userId);
                    intent.putExtra("role", role);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Log.e("StartActivity", "데이터 저장 실패: " + e.getMessage());
                    Toast.makeText(this, "저장 실패: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}