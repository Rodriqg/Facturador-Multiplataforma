package pe.vidrieria.facturador.emision;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.Trigger;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.support.CronTrigger;

import java.time.LocalTime;
import java.time.ZoneId;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name="facturador.emision-adapter",havingValue="sunat")
public class ResumenDiarioScheduler implements SchedulingConfigurer {
    private final PreparadorResumenesDiarios preparador;
    private final String hora;
    public ResumenDiarioScheduler(PreparadorResumenesDiarios preparador,
            @Value("${facturador.resumen-hora:23:00}") String hora) { this.preparador=preparador;this.hora=hora; }
    @Override public void configureTasks(ScheduledTaskRegistrar registrar) {
        LocalTime tiempo=LocalTime.parse(hora);
        Trigger trigger=new CronTrigger("0 "+tiempo.getMinute()+" "+tiempo.getHour()+" * * *", ZoneId.of("America/Lima"));
        registrar.addTriggerTask(preparador::preparar,trigger);
    }
}
