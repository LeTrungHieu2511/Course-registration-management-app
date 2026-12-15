package com.example.courseregistrationapp.repository;

import com.example.courseregistrationapp.model.CourseSection;
import com.example.courseregistrationapp.model.TimeSlot;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.*;

public class FirestoreCourseRepository {
 public interface Callback { void onResult(Exception error); }
 public interface SectionsListener { void onSections(List<CourseSection> sections); }
 public interface RegistrationsListener { void onSectionIds(List<String> sectionIds); }
 private final FirebaseFirestore db=FirebaseFirestore.getInstance();
 public void seedIfEmpty(){seedUsers();db.collection("sections").get().addOnSuccessListener(s->{if(!s.isEmpty())return;for(CourseSection c:seed())db.collection("sections").document(c.getId()).set(map(c));});}
 private void seedUsers(){String[][] users={{"SV001","Nguyễn Văn A","STUDENT","student1@huce.edu.vn"},{"SV002","Trần Thị B","STUDENT","student2@huce.edu.vn"},{"SV003","Lê Hoàng C","STUDENT","student3@huce.edu.vn"},{"SV004","Phạm Minh D","STUDENT","student4@huce.edu.vn"},{"AD001","Phòng Đào Tạo","ADMIN","daotao@huce.edu.vn"}};for(String[] u:users){Map<String,Object> data=new HashMap<>();data.put("studentId",u[0]);data.put("fullName",u[1]);data.put("role",u[2]);data.put("email",u[3]);db.collection("users").document(u[0]).set(data);}}
 public ListenerRegistration listen(SectionsListener listener){return db.collection("sections").addSnapshotListener((s,e)->{if(e!=null||s==null)return;List<CourseSection> out=new ArrayList<>();for(DocumentSnapshot d:s.getDocuments())out.add(read(d));listener.onSections(out);});}
 public ListenerRegistration listenRegistrations(String studentId,RegistrationsListener listener){return db.collection("registrations").whereEqualTo("studentId",studentId).addSnapshotListener((s,e)->{if(e!=null||s==null)return;List<String> ids=new ArrayList<>();for(DocumentSnapshot d:s.getDocuments()){String id=d.getString("sectionId");if(id!=null)ids.add(id);}listener.onSectionIds(ids);});}
 public static String userMessage(Exception error){String detail=error==null?"":String.valueOf(error.getMessage());if(detail.contains("ALREADY_REGISTERED"))return "Bạn đã đăng ký học phần này trên hệ thống rồi. Vui lòng kiểm tra ở tab Đã đăng ký.";if(detail.contains("SECTION_FULL"))return "Lớp học phần này đã hết chỗ trống.";if(detail.contains("PERMISSION_DENIED")||detail.contains("PERMISSION_DENIED"))return "Lỗi quyền truy cập cơ sở dữ liệu Firebase.";if(detail.contains("NOT_REGISTERED"))return "Bạn chưa đăng ký học phần này nên không thể hủy.";if(detail.contains("UNAVAILABLE")||detail.contains("network"))return "Không thể kết nối Firestore. Vui lòng kiểm tra mạng và thử lại.";return "Không thể hoàn tất thao tác với cơ sở dữ liệu. Vui lòng thử lại.";}
 public void register(String studentId,CourseSection c,Callback cb){String rid=studentId+"_"+c.getId();db.runTransaction(tx->{var sr=db.collection("sections").document(c.getId());var rr=db.collection("registrations").document(rid);DocumentSnapshot sec=tx.get(sr),reg=tx.get(rr);if(reg.exists())throw new IllegalStateException("ALREADY_REGISTERED");long n=sec.getLong("enrolled")==null?0:sec.getLong("enrolled");tx.update(sr,"enrolled",n+1);Map<String,Object> m=new HashMap<>();m.put("studentId",studentId);m.put("sectionId",c.getId());tx.set(rr,m);return null;}).addOnCompleteListener(t->cb.onResult(t.isSuccessful()?null:t.getException()));}
 public void cancel(String studentId,CourseSection c,Callback cb){String rid=studentId+"_"+c.getId();db.runTransaction(tx->{var sr=db.collection("sections").document(c.getId());var rr=db.collection("registrations").document(rid);DocumentSnapshot sec=tx.get(sr),reg=tx.get(rr);if(!reg.exists())throw new IllegalStateException("NOT_REGISTERED");long n=sec.getLong("enrolled")==null?0:sec.getLong("enrolled");tx.update(sr,"enrolled",Math.max(0,n-1));tx.delete(rr);return null;}).addOnCompleteListener(t->cb.onResult(t.isSuccessful()?null:t.getException()));}
 public void addSection(String code,String name,int credits,int capacity,Callback cb){
  String id=code.trim().toUpperCase(Locale.ROOT);
  if(id.isEmpty()||name.trim().isEmpty()||credits<=0||capacity<=0){cb.onResult(new IllegalArgumentException("Vui lòng nhập dữ liệu hợp lệ"));return;}
  Map<String,Object> data=new HashMap<>();data.put("sectionCode",id);data.put("courseName",name.trim());data.put("credits",credits);data.put("capacity",capacity);data.put("enrolled",0);data.put("slots",Collections.emptyList());
  db.collection("sections").document(id).set(data).addOnCompleteListener(t->cb.onResult(t.isSuccessful()?null:t.getException()));
 }
 public void addSection(String code,String name,int credits,int capacity,int dayOfWeek,int startPeriod,int endPeriod,String room,Callback cb){
  String id=code.trim().toUpperCase(Locale.ROOT);
  if(id.isEmpty()||name.trim().isEmpty()||credits<=0||capacity<=0||dayOfWeek<2||dayOfWeek>7||startPeriod<=0||endPeriod<startPeriod||room.trim().isEmpty()){cb.onResult(new IllegalArgumentException("Thông tin lớp học phần hoặc lịch học chưa hợp lệ"));return;}
  CourseSection section=new CourseSection(id,id,name.trim(),capacity,0,Collections.singletonList(new TimeSlot(dayOfWeek,startPeriod,endPeriod,room.trim())));
  Map<String,Object> data=map(section);data.put("credits",credits);
  db.collection("sections").document(id).set(data).addOnCompleteListener(t->cb.onResult(t.isSuccessful()?null:t.getException()));
 }
 public void deleteSection(String sectionId,Callback cb){db.collection("sections").document(sectionId).delete().addOnCompleteListener(t->cb.onResult(t.isSuccessful()?null:t.getException()));}
 private Map<String,Object> map(CourseSection c){Map<String,Object> m=new HashMap<>();m.put("sectionCode",c.getSectionCode());m.put("courseName",c.getCourseName());m.put("capacity",c.getCapacity());m.put("enrolled",c.getEnrolled());List<Map<String,Object>> a=new ArrayList<>();for(TimeSlot t:c.getSlots()){Map<String,Object>x=new HashMap<>();x.put("dayOfWeek",t.getDayOfWeek());x.put("startPeriod",t.getStartPeriod());x.put("endPeriod",t.getEndPeriod());x.put("room",t.getRoom());a.add(x);}m.put("slots",a);return m;}
 @SuppressWarnings("unchecked") private CourseSection read(DocumentSnapshot d){List<TimeSlot>a=new ArrayList<>();List<Map<String,Object>> raw=(List<Map<String,Object>>)d.get("slots");if(raw!=null)for(Map<String,Object>x:raw)a.add(new TimeSlot(((Number)x.get("dayOfWeek")).intValue(),((Number)x.get("startPeriod")).intValue(),((Number)x.get("endPeriod")).intValue(),String.valueOf(x.get("room"))));return new CourseSection(d.getId(),d.getString("sectionCode"),d.getString("courseName"),d.getLong("capacity").intValue(),d.getLong("enrolled").intValue(),a);}
 private List<CourseSection> seed(){return Arrays.asList(make("DBI302","Cơ sở dữ liệu phân tán",50,41,4,5,7,"H1-302"),make("INT3306","Phát triển Ứng dụng Mobile",50,35,2,1,3,"H1-302"),make("INT2204","Lập trình Hướng đối tượng",50,40,2,2,4,"H2-201"),make("SWE301","Phân tích thiết kế phần mềm",50,50,6,3,5,"C105"));}
 private CourseSection make(String id,String name,int cap,int n,int day,int start,int end,String room){return new CourseSection(id,id,name,cap,n,Collections.singletonList(new TimeSlot(day,start,end,room)));}
}
