package com.example.reservationapplication;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    // 위치 정보를 가져올 클라이언트 객체 선언
    private FusedLocationProviderClient fusedLocationClient;
    // 위치 업데이트를 받을 콜백 선언
    private LocationCallback locationCallback;

    // Firebase DB 참조 객체 선언
    private DatabaseReference databaseReference;
    private DatabaseReference reservationRef;


    private GoogleMap mMap;
    private Marker myMarker;


    private TextView tvDistance;


    // 점주 변수 선언 추가
    private RecyclerView rvReservations;
    private ReservationAdapter adapter;
    private List<Reservation> resList = new ArrayList<>();


    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            // 권한 요첨 팝업창의 결과를 받아오는 런처 선언
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fineLocationGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean coarseLocationGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);

                if (fineLocationGranted != null && fineLocationGranted) {
                    // 고정밀 위치 권한이 허용된 경우
                    Toast.makeText(this, "정밀 위치 권한이 허용되었습니다.", Toast.LENGTH_SHORT).show();
                    startLocationUpdates(); //실시간
                } else if (coarseLocationGranted != null && coarseLocationGranted) {
                    //대략적인 위치 권한만 허용된 경우
                    Toast.makeText(this, "대략적인 위치 권한이 허용되었습니다.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "위치 권한이 거부되었습니다. 앱사용이 제한될 수 있습니다.", Toast.LENGTH_SHORT).show();
                }
            });


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this); //화면 상하 탭바까지 확장 깔끔해짐
        setContentView(R.layout.activity_main);

        // Start 연결
        View mapLayout = findViewById(R.id.map_layout);
        View ownerDashboard = findViewById(R.id.owner_dashboard);

        // StartActivity에서 넘어온 role 확인
        String role = getIntent().getStringExtra("role");

        if ("owner".equals(role)) {
            // 식당 주인 UI
            findViewById(R.id.map_layout).setVisibility(View.GONE);
            findViewById(R.id.owner_dashboard).setVisibility(View.VISIBLE);
        } else {
            // 손님 UI
            findViewById(R.id.owner_dashboard).setVisibility(View.GONE);
            findViewById(R.id.map_layout).setVisibility(View.VISIBLE);
        }


        tvDistance = findViewById(R.id.tv_distance);

        // Firebase 초기화 및 저장 경로 설정
        // "users_location" 폴더를 가르킴

        // Firebase DB와 연결 안됨.
//        databaseReference = FirebaseDatabase.getInstance().getReference("users_location");
        // 직접 경로 지정하여 작성
        databaseReference = FirebaseDatabase.getInstance("https://reservationapplication-kmw-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("users_location");

        // FusedLocation 클라이언트 초기화
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // 위치가 바뀔 떄마다 실행될 콜백(리스너) 정의
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                if (locationResult == null) {
                    return;
                }
                // 실시간으로 받아온 위도(latitude)와 경도(Longitude)를 Logcat에 출력.
                double latitude = locationResult.getLastLocation().getLatitude();
                double longitude = locationResult.getLastLocation().getLongitude();

                // "MyLoc" 이라는 태그로 콘솔창에 찍기
                Log.d("MyLoc", "현재좌표 -> 위도: " + latitude + ", 경도: " + longitude);

                // 서버로 데이터 전송
                // 식별 가능한 내 유저 ID
                String userId = "user_kim001";

                // Firebase DB에 위도와 경도 값 덮어쓰기
                databaseReference.child(userId).child("latitude").setValue(latitude);
                databaseReference.child(userId).child("longitude").setValue(longitude);
            }
        };

        // 앱이 켜질 때 권한이 이미 있는지 체크, 없으면 요청
        checkLocationPermissions();

        //화면 확장관련 문제 해결 기본 코드
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // mpa 영역을 찾아서 비동기적으로 지도를 불러옴
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // 스피너 연결
        // 전체 시간대 리스트

        reservationRef = FirebaseDatabase.getInstance("https://reservationapplication-kmw-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("reservation");

        Spinner spinnerTime = findViewById(R.id.spinner_time);
        List<String> allTimes = new ArrayList<>(Arrays.asList("18:00", "19:00", "20:00", "21:00"));

        // Firebase에서 예약 데이터 읽어와서 필터링
        reservationRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                boolean isReserved = false; // 예약 여부 확인 변수
                String myReservationId = "";

                List<String> availableTimes = new ArrayList<>(allTimes);
                String currentUserId = "user_kim001"; // 비교할 ID

                for (DataSnapshot data : snapshot.getChildren()) {
                    // 🟢 객체 대신 직접 필드값을 가져와서 안전하게 비교
                    String resUserId = data.child("userId").getValue(String.class);
                    String resTime = data.child("resTime").getValue(String.class);

                    if (resTime != null) {
                        // 예약된 시간은 목록에서 삭제
                        availableTimes.remove(resTime);
                    }
                }

                for (DataSnapshot data : snapshot.getChildren()) {
                    Reservation res = data.getValue(Reservation.class);
                    if (res != null) {
                        // 예약된 시간은 목록에서 삭제
                        availableTimes.remove(res.resTime);
                    }
                }

                // 3. 필터링된 리스트를 Spinner에 적용
                ArrayAdapter<String> adapter = new ArrayAdapter<>(MainActivity.this,
                        android.R.layout.simple_spinner_item, availableTimes);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerTime.setAdapter(adapter);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });


        // 버튼 연결
        Button btnReserve = findViewById(R.id.btn_reserve);

        // 예약 버튼 연결
        btnReserve.setOnClickListener(v -> {
            // 🟢 스피너에서 실제 선택된 값을 가져오도록 수정
            if (spinnerTime.getSelectedItem() == null) {
                Toast.makeText(this, "예약 가능한 시간이 없습니다.", Toast.LENGTH_SHORT).show();
                return;
            }
            String selectedTime = spinnerTime.getSelectedItem().toString();
            String userId = "user_kim001";

            // 🟢 클래스 멤버 변수인 reservationRef를 사용
            Reservation myReservation = new Reservation(userId, "맛있는 식당", selectedTime, 2, 0);

            reservationRef.child(userId).setValue(myReservation)
                    .addOnSuccessListener(aVoid -> Toast.makeText(this, "예약 완료: " + selectedTime, Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e -> Toast.makeText(this, "예약 실패", Toast.LENGTH_SHORT).show());
        });

        if ("owner".equals(role)) {
            btnReserve.setVisibility(View.GONE);
        }

        btnReserve.setOnClickListener(v -> {
            String selectedTime = spinnerTime.getSelectedItem().toString();
            String userId = "user_kim001";

            // 예약 데이터 폴더
            DatabaseReference reservationRef = FirebaseDatabase.getInstance("https://reservationapplication-kmw-default-rtdb.asia-southeast1.firebasedatabase.app")
                    .getReference("reservation");

            // 예약 상세 정보 객체 생성
            Reservation myReservation = new Reservation(
                    userId,
                    "맛있는 식당",
                    selectedTime, // 선택한 시간
                    2,
                    0
            );

            // DB에 "reservations" 폴더를 생성, 예약 정보 저장
            reservationRef.child(userId).setValue(myReservation)
                    .addOnSuccessListener(aVoid -> {
                        // 성공 시 메세지
                        Log.d("TestCode", "저장 완료: DB에 1이 들어갔어야 함");
                        Toast.makeText(this, "예약이 성공적으로 완료되었습니다.", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "에약 실패: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        });

        // 점주 화면 기능
        rvReservations = findViewById(R.id.rv_reservations);
        rvReservations.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ReservationAdapter(resList);
        rvReservations.setAdapter(adapter);

        // DB에서 예약 데이터 가져오기(점주 전용)
        if ("owner".equals(role)) {
            DatabaseReference reservationRef = FirebaseDatabase.getInstance("https://reservationapplication-kmw-default-rtdb.asia-southeast1.firebasedatabase.app")
                    .getReference("reservation");
            reservationRef.addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    resList.clear();
                    // 리스트 자식 수 로그 출력
                    Log.d("CheckData", "받아온 예약 개수: " + snapshot.getChildrenCount());

                    for (DataSnapshot data : snapshot.getChildren()) {
                        // 데이터를 객체로 만들기 전 db 체크
                        Log.d("CheckValue", "DB 데이터 확인: " + data.getValue().toString());

                        Reservation res = data.getValue(Reservation.class);

                        Log.d("CheckValue", "객체 변환 후 status: " + res.status);

                        resList.add(res);
                    }
                    adapter.notifyDataSetChanged();
                }

                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        // 가상의 가게
        LatLng restaurantLoc = new LatLng(35.1587, 129.0300);

        // 식당 마커 생성 (한번만)
        mMap.addMarker(new MarkerOptions()
                .position(restaurantLoc)
                .title("맛있는 식당"));

        // 유저 위치를 DB에서 실시간으로 받아 처리
        // 임의 id
        String userId = "user_kim001";
        // Firebase DB에서 내 위치 데이터를 실시간으로 들고 있는 리스너
        databaseReference.child(userId).addValueEventListener(new ValueEventListener() {

            @Override
            public  void  onDataChange(@NonNull DataSnapshot snapshot) {
                // 데이터가 있으면
                if (snapshot.exists()) {
                    // Firebase에서 좌표 가져오기
                    Double lat = snapshot.child("latitude").getValue(Double.class);
                    Double lng = snapshot.child("longitude").getValue(Double.class);

                    if (lat != null && lng != null) {
                        LatLng myLoc = new LatLng(lat, lng);

                        // 마커가 처음 생기는 경우 새로 만들고 카메라 이동
                        if (myMarker == null) {
                            myMarker = mMap.addMarker(new MarkerOptions()
                                    .position(myLoc)
                                    .title("내 실시간 위치"));
                            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(myLoc, 17f)); // 17f는 확대 정도
                        } else {
                            myMarker.setPosition(myLoc);
                        }


                        // 거리 계산
                        float[] results = new float[1];
                        // 두 지점의 거리를 계산하는 메서드
                        Location.distanceBetween(
                                myLoc.latitude, myLoc.longitude,
                                restaurantLoc.latitude, restaurantLoc.longitude,
                                results
                        );

                        // UI 업데이트
                        String distanceText = String.format("내 위치로부터 거리: %.1f m", results[0]);
                        tvDistance.setText(distanceText);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("FirebaseErr", "데이터 읽기 싫패: " + error.getMessage());
            }
        });
    }

    private void checkLocationPermissions() {
        // 현재 앱에 정밀 위치 권한이 있는지 체크
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        == PackageManager.PERMISSION_GRANTED) {
            // 이미 권한이 있음, 위치 추적 시작
            startLocationUpdates();
        } else {
            // 권한이 없으면 권한 요청 팝업창 띄움
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    // 실시간 위치 데이터를 가져오는 비즈니스 로직
    private void startLocationUpdates() {
        // 위치 요청 규칙 설정 (5초:5000틱 마다, 가장 정확한 GPS 사용)
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
                .setMinUpdateIntervalMillis(2000) // 최소 갱신시간 2초:2000틱
                .build();

        // 권한 재확인 (안드로이드 보안상 필수 요구사항)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // FusedLocationClient에게 위치 업데이트 요청
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
        Toast.makeText(this, "위치 추적 시작.", Toast.LENGTH_SHORT).show();
    }

    // 앱이 백그라운드로 가거나 종료될 때 배터리 소모를 줄이기 위해 위치 추적 중지
    @Override
    protected  void onPause() {
        super.onPause();
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
            Log.d("MyLoc", "위치 주적 일시 정지 (배터리 절약)");
        }
    }

    // 앱이 다시 화면으로 돌아왔을 때 위치 추적 다시 실행
    @Override
    protected void onResume() {
        super.onResume();

        // 위치 클라이언트가 살아 있는지 확인하고 권한이 있는지 다시 확인
        if (fusedLocationClient != null && locationCallback != null) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {
                // 이상이 없으므로 다시 위치 추적 실행
                startLocationUpdates();
                Log.d("MyLoc", "위치 추적 재시작 (화면 복귀 완료");
            }
        }
    }
}