package com.example.reservationapplication;

public class Reservation {
    // 유저 id
    public String userId;
    // 가게 이름
    public String storeName;
    // 예약 시간
    public String resTime;
    // 인수
    public int peopleCount;
    // 0: 확정, 1: 취소, 2: 모집중
    // DB와 코드의 변수명을 강제로 고정
    @com.google.firebase.database.PropertyName("status")
    public int status;

    // Firebase가 데이터를 읽어올 때 필요한 기본 생성자
    public Reservation() {}

    public Reservation(String userId, String storeName,
                       String resTime,
                       int peopleCount,
                       int status) {
        this.userId = userId;
        this.storeName = storeName;
        this.resTime = resTime;
        this.peopleCount = peopleCount;
        this.status = status;
    }
}