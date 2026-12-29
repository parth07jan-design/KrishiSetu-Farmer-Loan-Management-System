package in.farmerloan;
import jakarta.persistence.*;import jakarta.validation.constraints.*;import java.math.BigDecimal;import java.time.LocalDate;
@Entity @Table(name="farmer_loan_applications") public class Loan{
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
@NotBlank public String farmerName;@NotBlank public String phone;@NotBlank public String village;@NotBlank public String purpose;
@NotNull @DecimalMin("1000.00") public BigDecimal amount;@NotNull @Min(1) @Max(120) public Integer tenureMonths;
public String status="PENDING";public LocalDate applicationDate=LocalDate.now();
}