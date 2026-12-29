package in.farmerloan;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "farmer_loan_payments")
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "loan_id", nullable = false)
    public Loan loan;

    public BigDecimal amount;
    public LocalDate paymentDate = LocalDate.now();
    public String method = "Cash";
    public String note;
}