package ifce.sglif.backend.shared.infrastructure;

import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Ensures {@code @Transactional} advisor runs outer (order=100) to {@code @Auditavel} AOP advice (order=200),
 * so audit failures (including missing actor per RF-11) roll back the business transaction atomically.
 */
@Configuration(proxyBeanMethods = false)
@EnableTransactionManagement(order = 100)
public class TransactionOrderingConfig {
}
