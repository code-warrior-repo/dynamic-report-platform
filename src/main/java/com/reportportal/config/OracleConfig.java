package com.reportportal.config;
import com.reportportal.repository.oracle.jpa.AppConfigRepository;
import javax.sql.DataSource;import org.springframework.context.annotation.*;import org.springframework.beans.factory.annotation.Value;import org.springframework.boot.jdbc.DataSourceBuilder;import org.springframework.data.jpa.repository.config.EnableJpaRepositories;import org.springframework.orm.jpa.*;import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;import org.springframework.transaction.PlatformTransactionManager;import org.springframework.transaction.annotation.EnableTransactionManagement;import java.util.Map;
@Configuration @Profile("oracle") @EnableTransactionManagement @EnableJpaRepositories(basePackageClasses=AppConfigRepository.class)
public class OracleConfig {
 @Bean DataSource dataSource(@Value("${portal.oracle.url}") String url,@Value("${portal.oracle.username}") String user,@Value("${portal.oracle.password}") String password){return DataSourceBuilder.create().driverClassName("oracle.jdbc.OracleDriver").url(url).username(user).password(password).build();}
 @Bean LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource ds){var f=new LocalContainerEntityManagerFactoryBean();f.setDataSource(ds);f.setPackagesToScan("com.reportportal.entity.oracle");f.setJpaVendorAdapter(new HibernateJpaVendorAdapter());f.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto","validate","hibernate.dialect","org.hibernate.dialect.OracleDialect"));return f;}
 @Bean PlatformTransactionManager transactionManager(jakarta.persistence.EntityManagerFactory emf){return new JpaTransactionManager(emf);}
}
