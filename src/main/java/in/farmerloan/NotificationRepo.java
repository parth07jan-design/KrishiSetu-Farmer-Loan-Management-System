package in.farmerloan;
import org.springframework.data.jpa.repository.JpaRepository;import java.util.List;
public interface NotificationRepo extends JpaRepository<AppNotification,Long>{
 List<AppNotification> findTop100ByOrderByCreatedAtDesc();
}
