package in.farmerloan;
import jakarta.persistence.*;import java.time.LocalDateTime;
@Entity @Table(name="app_notifications")
public class AppNotification {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String recipientType; public Long recipientId; public String title;
 @Column(length=1200) public String message; public String channel; public String deliveryStatus;
 public LocalDateTime createdAt=LocalDateTime.now(); public boolean isRead=false;
 public AppNotification(){}
 public AppNotification(String type,Long recipientId,String title,String message,String channel,String status){
  this.recipientType=type;this.recipientId=recipientId;this.title=title;this.message=message;this.channel=channel;this.deliveryStatus=status;this.createdAt=LocalDateTime.now();
 }
}
