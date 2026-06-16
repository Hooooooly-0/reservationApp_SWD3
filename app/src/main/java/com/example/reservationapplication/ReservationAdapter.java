package com.example.reservationapplication;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.List;

public class ReservationAdapter extends RecyclerView.Adapter<ReservationAdapter.ViewHolder> {
    private List<Reservation> reservationList;

    public ReservationAdapter(List<Reservation> list) { this.reservationList = list; }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_reservation, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Reservation res = reservationList.get(position);
        holder.tvName.setText(res.userId);
        holder.tvTime.setText(res.resTime);

        Log.d("Adapter", "예약자: " + res.userId);


        // 상태 버튼이 예약 취소중에만 보임
        // 가정: status 0=예약중, 1=취소됨, 2=모집중
        if (res.status == 2) {
            // 모집중 비활성화
            holder.itemView.setBackgroundColor(Color.parseColor("#FFF3E0"));
            holder.btnRecruit.setVisibility(View.VISIBLE);
            holder.btnRecruit.setText("모집 중");
            holder.btnRecruit.setText("모집 중");
            holder.btnRecruit.setEnabled(false);
        } else if (res.status == 1) {
            // 취소됨 상태에서 활성화
            holder.itemView.setBackgroundColor(Color.parseColor("#FFEBEE"));
            holder.btnRecruit.setVisibility(View.VISIBLE);
            holder.btnRecruit.setText("모집 시작");
            holder.btnRecruit.setEnabled(true);

            // 버튼 클릭 시 모집중 상태로 변경하는 로직
            holder.btnRecruit.setOnClickListener(v -> {
                DatabaseReference dbRef = FirebaseDatabase.getInstance("https://reservationapplication-kmw-default-rtdb.asia-southeast1.firebasedatabase.app")
                        .getReference("reservation");

                // 해당 유저의 status 필드를 2로 업데이트
                dbRef.child(res.userId).child("status").setValue(2)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(v.getContext(), "빈자리 모집을 시작합니다! (상태: 모집중)", Toast.LENGTH_SHORT).show();
                            // 필요하다면 리스트를 즉시 갱신하거나 버튼 색상을 바꿀 수 있습니다.
                        });
            });
        } else  {
            holder.itemView.setBackgroundColor(Color.WHITE);
            holder.btnRecruit.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() { return reservationList.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvTime;
        Button btnRecruit;
        public ViewHolder(View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_user_name);
            tvTime = itemView.findViewById(R.id.tv_res_time);
            btnRecruit = itemView.findViewById(R.id.btn_recruit);
        }
    }
}