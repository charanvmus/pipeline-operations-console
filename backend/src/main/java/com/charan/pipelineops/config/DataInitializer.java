package com.charan.pipelineops.config;
import com.charan.pipelineops.domain.*;
import com.charan.pipelineops.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
/** Seeds demo users and sample pipelines. Demo credentials are documented in the README and are not for production. */
@Component
public class DataInitializer implements CommandLineRunner {
    private final AppUserRepository users; private final PipelineRepository pipelines; private final PasswordEncoder encoder;
    public DataInitializer(AppUserRepository users,PipelineRepository pipelines,PasswordEncoder encoder){
        this.users=users;this.pipelines=pipelines;this.encoder=encoder;}
    @Override public void run(String... args){
        seedUser("admin","admin123",Role.ADMIN);
        seedUser("operator","operator123",Role.OPERATOR);
        seedUser("viewer","viewer123",Role.VIEWER);
        if(pipelines.count()==0){
            pipelines.save(new Pipeline("daily_orders_lakehouse","Orders from the commerce API into lakehouse marts",
                "Commerce API","Lakehouse (Delta)","0 2 * * *","data-platform",true));
            pipelines.save(new Pipeline("customer_scd2_snapshot","SCD Type 2 customer dimension snapshot",
                "CRM Postgres","Warehouse marts","0 3 * * *","analytics-eng",true));
            pipelines.save(new Pipeline("legacy_report_export","Legacy nightly report export (disabled)",
                "Warehouse","SFTP reports","0 5 * * 1","data-platform",false));
        }
    }
    private void seedUser(String username,String password,Role role){
        if(!users.existsByUsername(username)) users.save(new AppUser(username,encoder.encode(password),role));
    }
}
