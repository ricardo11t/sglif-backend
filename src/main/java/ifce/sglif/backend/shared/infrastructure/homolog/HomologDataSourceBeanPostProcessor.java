package ifce.sglif.backend.shared.infrastructure.homolog;

import javax.sql.DataSource;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(HomologProperties.class)
public class HomologDataSourceBeanPostProcessor implements BeanPostProcessor {

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if ("dataSource".equals(beanName)
                && bean instanceof DataSource ds
                && !(bean instanceof HomologSchemaAwareDataSource)) {
            return new HomologSchemaAwareDataSource(ds);
        }
        return bean;
    }
}
