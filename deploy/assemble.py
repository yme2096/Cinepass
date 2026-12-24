"""Build the single-process demo from the original service sources."""
from pathlib import Path
import shutil, re
out=Path('combined')
root=out/'src/main/java/com/cinepass'
root.mkdir(parents=True)
for name in ['movie','booking','payment','user']:
    src=Path('Backend')/(name+'-service')/'src/main/java/com/cinepass'/name
    shutil.copytree(src,root/name,ignore=shutil.ignore_patterns('*Application.java'))
pom=Path('Backend/user-service/pom.xml').read_text()
pom=pom.replace('com.mysql','org.postgresql').replace('mysql-connector-j','postgresql')
pom=re.sub('<!-- Eureka -->.*?<!-- JWT -->','',pom,flags=re.S)
pom=re.sub('<dependencyManagement>.*?</dependencyManagement>','',pom,flags=re.S)
(out/'pom.xml').write_text(pom)
(out/'src/main/resources').mkdir()
shutil.copy('deploy/application.properties',out/'src/main/resources')
for f in Path('deploy').glob('*.java'):
    shutil.copy(f,root/f.name)
def change(path,old,new):
    f=root/path
    s=f.read_text()
    assert old in s, (path,old)
    f.write_text(s.replace(old,new))
change('movie/entity/Movie.java','@Lob','')
change('movie/entity/Movie.java','MEDIUMBLOB','bytea')
change('movie/config/DataSeeder.java','@Configuration','@Configuration("movieSeeds")')
change('user/exception/GlobalExceptionHandler.java','@RestControllerAdvice','@RestControllerAdvice(name="userErrors",basePackages="com.cinepass.user")')
change('user/exception/GlobalExceptionHandler.java','exception.getMessage()','"Invalid account details or account already exists"')
change('user/security/SecurityConfig.java','// PUBLIC AUTH APIs','''
                        .requestMatchers("/", "/index.html", "/assets/**", "/health", "/error").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/movies/**", "/api/shows/**").permitAll()
                        .requestMatchers("/api/admin/**","/api/movies/**","/api/payments/**").hasRole("ADMIN")
                        .requestMatchers(org.springframework.http.HttpMethod.DELETE,"/api/bookings/**").denyAll()
''')
change('booking/repository/ShowSeatRepository.java','List<ShowSeat> findByShowIdAndSeatNumberIn','@org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)\n    List<ShowSeat> findByShowIdAndSeatNumberIn')
change('booking/service/BookingService.java','if (show.getPrice() == null ||','if (!show.getMovieId().equals(request.movieId()) || request.seatNumbers().isEmpty() || show.getPrice() == null ||')
(root/'booking/client/PaymentClient.java').unlink()
(root/'booking/controller/BookingController.java').unlink()
pom=(out/'pom.xml').read_text().replace('</dependencies>','''<dependency>
 <groupId>com.h2database</groupId><artifactId>h2</artifactId><scope>runtime</scope>
</dependency></dependencies>''')
(out/'pom.xml').write_text(pom)
