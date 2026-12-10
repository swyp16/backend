package kr.moadream;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackages;
import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMembers;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.properties.HasAnnotations;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Transient;
import jakarta.validation.Valid;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.Timer;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.common.Policy;
import kr.moadream.common.persistence.BaseEntity;
import org.jooq.PlainSQL;
import org.junit.jupiter.api.Test;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.Schedules;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.web.bind.annotation.RestController;

/**
 * CI 가 막는 코드 규칙. 대상 클래스가 없는 규칙은 통과하고, 분석 대상이 비면 마지막 테스트가 실패한다.
 * jOOQ 생성 코드(kr.moadream.jooq)는 SQL·시간·금액 규칙에서 뺀다.
 */
@AnalyzeClasses(packages = "kr.moadream", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String JOOQ_GENERATED = "kr.moadream.jooq..";

    @ArchTest
    static final ArchRule 요청_응답_DTO는_엔티티에_의존하지_않는다 = noClasses()
            .that().haveSimpleNameEndingWith("Request")
            .or().haveSimpleNameEndingWith("Response")
            .should().dependOnClassesThat().areAnnotatedWith(Entity.class)
            .because("DTO 는 엔티티 대신 필요한 값만 받는다")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule 컨트롤러는_Repository와_엔티티에_직접_의존하지_않는다 = noClasses()
            .that().areAnnotatedWith(RestController.class)
            .should().dependOnClassesThat().areAssignableTo(Repository.class)
            .orShould().dependOnClassesThat()
            .areAnnotatedWith(org.springframework.stereotype.Repository.class)
            .orShould().dependOnClassesThat().areAnnotatedWith(Entity.class)
            .because("컨트롤러는 서비스만 부르고, 비즈니스 로직과 데이터 접근은 서비스가 맡는다")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule 컨트롤러_클래스에_트랜잭션을_걸지_않는다 = noClasses()
            .that().areAnnotatedWith(RestController.class)
            .should().beAnnotatedWith(org.springframework.transaction.annotation.Transactional.class)
            .orShould().beAnnotatedWith(jakarta.transaction.Transactional.class)
            .because("트랜잭션은 서비스가 연다")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule 컨트롤러_메서드에_트랜잭션을_걸지_않는다 = noMethods()
            .that().areDeclaredInClassesThat().areAnnotatedWith(RestController.class)
            .should().beAnnotatedWith(org.springframework.transaction.annotation.Transactional.class)
            .orShould().beAnnotatedWith(jakarta.transaction.Transactional.class)
            .because("트랜잭션은 서비스가 연다")
            .allowEmptyShould(true);

    // 범위 검사는 PageQuery 생성자가 한다. @Valid·@Min·@Max 는 Swagger 스키마와 문서의 계약을 한곳에 두려고 남긴다.
    @ArchTest
    static final ArchRule 목록_API는_PageQuery로_받고_PageResponse로_내린다 = methods()
            .that().areDeclaredInClassesThat().haveSimpleNameEndingWith("Api")
            .should(takePageQueryIffReturnPageResponse())
            .because("목록은 page·size 를 PageQuery 로 받고 PageResponse 로 내린다(ADR 0028)")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule API는_Spring_Data_페이지_타입을_쓰지_않는다 = noClasses()
            .that().haveSimpleNameEndingWith("Api")
            .or().areAnnotatedWith(RestController.class)
            .should().dependOnClassesThat()
            .resideInAnyPackage("org.springframework.data.domain..", "org.springframework.data.web..")
            .because("페이지 요청·응답은 PageQuery·PageResponse 로만 한다(ADR 0028)")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule 패키지_사이에_순환이_없다 = slices()
            .matching("kr.moadream.(*)..")
            .should().beFreeOfCycles()
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule Query_애노테이션을_쓰지_않는다 = noMethods()
            .should().beAnnotatedWith(Query.class)
            .orShould().beAnnotatedWith(NativeQuery.class)
            .because("메서드 이름 쿼리로 안 되는 조회는 jOOQ 로 쓴다");

    @ArchTest
    static final ArchRule jOOQ에_SQL_문자열을_넘기지_않는다 = noClasses()
            .that().resideOutsideOfPackage(JOOQ_GENERATED)
            .should().callCodeUnitWhere(target(annotatedWith(PlainSQL.class)))
            .because("생성된 테이블·컬럼으로 쿼리를 만든다");

    @ArchTest
    static final ArchRule LocalDateTime을_쓰지_않는다 = noClasses()
            .that().resideOutsideOfPackage(JOOQ_GENERATED)
            .should().dependOnClassesThat().belongToAnyOf(LocalDateTime.class)
            .because("시간은 Instant 로 다룬다");

    @ArchTest
    static final ArchRule 현재_시각은_Clock_빈으로만_얻는다 = noClasses()
            .that().doNotHaveFullyQualifiedName("kr.moadream.common.CommonConfig")
            .and().resideOutsideOfPackage(JOOQ_GENERATED)
            .should().callMethodWhere(nowWithoutClock())
            .orShould().callMethodWhere(DescribedPredicate.describe("Clock.system*()",
                    call -> call.getTargetOwner().isEquivalentTo(Clock.class) && call.getName().startsWith("system")))
            .orShould().callMethod(System.class, "currentTimeMillis")
            .orShould().callConstructor(Date.class)
            .because("현재 시각은 Clock 빈을 주입받아 Instant.now(clock), LocalDate.now(clock.withZone(CommonConfig.KST)) 처럼 얻는다");

    @ArchTest
    static final ArchRule 엔티티는_BaseEntity를_상속한다 = classes()
            .that().areAnnotatedWith(Entity.class)
            .should().beAssignableTo(BaseEntity.class)
            .because("PK(NanoID 12자)와 생성·수정 시각을 BaseEntity 한곳에서 관리한다")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule PK는_BaseEntity에서만_정의한다 = noMembers()
            .that().areDeclaredInClassesThat().doNotBelongToAnyOf(BaseEntity.class)
            .should().beAnnotatedWith(Id.class)
            .orShould().beAnnotatedWith(EmbeddedId.class)
            .orShould().beAnnotatedWith(GeneratedValue.class)
            .because("PK 는 BaseEntity 의 NanoID 하나뿐이다");

    @ArchTest
    static final ArchRule 금액_필드는_long이다 = fields()
            .that().haveNameMatching("(?i).*(amount|price)")
            .and().areNotStatic()
            .and().areDeclaredInClassesThat().resideOutsideOfPackage(JOOQ_GENERATED)
            .should().haveRawType(long.class)
            .orShould().haveRawType(Long.class)
            .because("금액은 원 단위 정수다. 이름이 Amount·Price 로 끝나는 필드가 대상이다")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule 엔티티의_enum은_문자열로_저장한다 = fields()
            .that(persistentEnumFields())
            .should(beEnumeratedAsString())
            .because("enum 은 @Enumerated(EnumType.STRING) 으로 저장한다")
            .allowEmptyShould(true);

    private static final List<String> FORBIDDEN_ALLOWED = List.of(
            "kr.moadream.auth.adapter.inbound.web.SecurityConfig",
            "kr.moadream.common.security.AdminApiSecurityConfiguration");

    @ArchTest
    static final ArchRule FORBIDDEN은_정해진_설정_클래스에서만_쓴다 = classes()
            .that(DescribedPredicate.describe("정해진 설정 클래스(중첩 클래스 포함)가 아니다",
                    javaClass -> FORBIDDEN_ALLOWED.stream().noneMatch(allowed ->
                            javaClass.getName().equals(allowed) || javaClass.getName().startsWith(allowed + "$"))))
            .should(notUseForbidden())
            .because("다른 회원의 리소스는 kr.moadream.common.NotFoundException(404)으로 응답한다");

    /** ShedLock 은 아직 의존성에 없어서 애너테이션을 이름으로 찾는다. 메타 애너테이션도 본다(ADR 0030). */
    @ArchTest
    static final ArchRule 정기_작업은_ShedLock으로_한_인스턴스에서만_돈다 = methods()
            .that().areMetaAnnotatedWith(Scheduled.class)
            .or().areMetaAnnotatedWith(Schedules.class)
            .should().beMetaAnnotatedWith("net.javacrumbs.shedlock.spring.annotation.SchedulerLock")
            .because("배포 중 두 인스턴스가 함께 뜨면 @Scheduled 작업이 두 번 돈다")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule 정기_작업은_Scheduled로만_등록한다 = noClasses()
            .should().dependOnClassesThat().areAssignableTo(TaskScheduler.class)
            .orShould().dependOnClassesThat().areAssignableTo(SchedulingConfigurer.class)
            .orShould().dependOnClassesThat().areAssignableTo(ScheduledTaskRegistrar.class)
            .orShould().dependOnClassesThat().areAssignableTo(ScheduledExecutorService.class)
            .orShould().dependOnClassesThat().areAssignableTo(Timer.class)
            .orShould().callMethodWhere(DescribedPredicate.describe("Executors.new*Scheduled*()",
                    call -> call.getTargetOwner().isEquivalentTo(Executors.class)
                            && call.getName().contains("Scheduled")))
            .because("@Scheduled 밖에서 등록한 작업은 @SchedulerLock 검사를 피한다");

    // 헥사고날 구조(ADR 0025): domain, application, adapter 하위 패키지가 있는 도메인에 적용된다.

    @ArchTest
    static final ArchRule 도메인_모델은_순수_Java다 = noClasses()
            .that().resideInAPackage("kr.moadream.*.domain..")
            .should().dependOnClassesThat(resideOutsideOfPackages("java..", "kr.moadream.*.domain..")
                    .and(not(belongToAnyOf(Policy.class))))
            .because("저장·웹·보안은 adapter 가 맡는다. 기획 숫자 규칙(Policy)만 쓸 수 있다")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule application은_adapter에_의존하지_않는다 = noClasses()
            .that().resideInAPackage("kr.moadream.*.application..")
            .should().dependOnClassesThat().resideInAPackage("kr.moadream.*.adapter..")
            .because("application 은 port 로만 바깥과 이어진다")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule 들어오는_adapter는_나가는_adapter에_의존하지_않는다 = noClasses()
            .that().resideInAPackage("kr.moadream.*.adapter.inbound..")
            .should().dependOnClassesThat().resideInAPackage("kr.moadream.*.adapter.outbound..")
            .because("adapter 사이는 application 을 거친다")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule 나가는_adapter는_들어오는_adapter에_의존하지_않는다 = noClasses()
            .that().resideInAPackage("kr.moadream.*.adapter.outbound..")
            .should().dependOnClassesThat().resideInAPackage("kr.moadream.*.adapter.inbound..")
            .because("adapter 사이는 application 을 거친다")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule 다른_도메인은_port_inbound로만_부른다 = classes()
            .that().resideInAPackage("kr.moadream..")
            .should(callOtherDomainsOnlyThroughInPorts())
            .allowEmptyShould(true);

    @ArchTest
    static void 분석_대상이_비어_있지_않다(JavaClasses classes) {
        assertThat(classes.contain(MoadreamApplication.class)).isTrue();
    }

    @Test
    void 락_없는_정기_작업을_잡는다() {
        JavaClasses sample = new ClassFileImporter().importClasses(LocklessJob.class);

        assertThatThrownBy(() -> 정기_작업은_ShedLock으로_한_인스턴스에서만_돈다.check(sample))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("LocklessJob.run()");
    }

    @Test
    void TaskScheduler로_직접_등록한_작업을_잡는다() {
        JavaClasses sample = new ClassFileImporter().importClasses(ManualJob.class);

        assertThatThrownBy(() -> 정기_작업은_Scheduled로만_등록한다.check(sample))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("ManualJob");
    }

    @Test
    void 메타_애너테이션으로_건_정기_작업도_잡는다() {
        JavaClasses sample = new ClassFileImporter().importClasses(MetaScheduledJob.class);

        assertThatThrownBy(() -> 정기_작업은_ShedLock으로_한_인스턴스에서만_돈다.check(sample))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("MetaScheduledJob.run()");
    }

    @Test
    void Timer와_ScheduledExecutor로_만든_작업을_잡는다() {
        JavaClasses sample = new ClassFileImporter().importClasses(TimerJob.class, ExecutorJob.class);

        assertThatThrownBy(() -> 정기_작업은_Scheduled로만_등록한다.check(sample))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("TimerJob")
                .hasMessageContaining("ExecutorJob");
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @Scheduled(fixedDelay = 60_000)
    @interface EveryMinute {
    }

    static class MetaScheduledJob {

        @EveryMinute
        void run() {
        }
    }

    static class TimerJob {

        final Timer timer = new Timer();
    }

    static class ExecutorJob {

        void start() {
            Executors.newSingleThreadScheduledExecutor();
        }
    }

    static class ManualJob {

        ManualJob(TaskScheduler scheduler) {
            scheduler.scheduleWithFixedDelay(() -> { }, Duration.ofMinutes(1));
        }
    }

    static class LocklessJob {

        @Scheduled(fixedDelay = 60_000)
        void run() {
        }
    }

    /** 헥사고날 구조인 다른 도메인의 클래스는 application.port.inbound 에 있는 것만 쓴다. */
    private static ArchCondition<JavaClass> callOtherDomainsOnlyThroughInPorts() {
        return new ArchCondition<>("다른 도메인은 application.port.inbound 으로만 부른다") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                String from = domainOf(origin.getPackageName());
                for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
                    String target = dependency.getTargetClass().getPackageName();
                    String to = domainOf(target);
                    boolean hexagonal = target.matches("kr\\.moadream\\.[^.]+\\.(domain|application|adapter)(\\..+)?");
                    String inPort = "kr.moadream." + to + ".application.port.inbound";
                    if (to != null && !to.equals(from) && hexagonal
                            && !(target.equals(inPort) || target.startsWith(inPort + "."))) {
                        events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
                    }
                }
            }
        };
    }

    /** PageQuery 를 받는 메서드와 PageResponse 를 반환하는 메서드가 같아야 한다. */
    private static ArchCondition<JavaMethod> takePageQueryIffReturnPageResponse() {
        return new ArchCondition<>("PageQuery 를 @Valid @ParameterObject 로 받으면 PageResponse 를 반환하고, PageResponse 를 반환하면 PageQuery 를 받는다") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                boolean takes = method.getRawParameterTypes().stream().anyMatch(t -> t.isEquivalentTo(PageQuery.class));
                boolean returns = method.getRawReturnType().isEquivalentTo(PageResponse.class);
                if (takes != returns) {
                    events.add(SimpleConditionEvent.violated(method, method.getFullName()));
                }
                method.getParameters().stream()
                        .filter(p -> p.getRawType().isEquivalentTo(PageQuery.class))
                        .filter(p -> !p.isAnnotatedWith(Valid.class) || !p.isAnnotatedWith(ParameterObject.class))
                        .forEach(p -> events.add(SimpleConditionEvent.violated(method,
                                method.getFullName() + " 의 PageQuery 에 @Valid·@ParameterObject 가 없다")));
            }
        };
    }

    /** HttpStatus.FORBIDDEN 을 읽거나 @ResponseStatus(FORBIDDEN) 을 클래스·메서드에 붙인다. */
    private static ArchCondition<JavaClass> notUseForbidden() {
        return new ArchCondition<>("HttpStatus.FORBIDDEN 을 쓰지 않는다") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                origin.getFieldAccessesFromSelf().stream()
                        .filter(access -> access.getTargetOwner().isEquivalentTo(HttpStatus.class)
                                && access.getName().equals("FORBIDDEN"))
                        .forEach(access -> events.add(SimpleConditionEvent.violated(access, access.getDescription())));
                if (forbiddenStatus(origin)) {
                    events.add(SimpleConditionEvent.violated(origin, origin.getName() + " 에 @ResponseStatus(FORBIDDEN)"));
                }
                origin.getMethods().stream().filter(ArchitectureTest::forbiddenStatus).forEach(method ->
                        events.add(SimpleConditionEvent.violated(method, method.getFullName() + " 에 @ResponseStatus(FORBIDDEN)")));
            }
        };
    }

    private static boolean forbiddenStatus(HasAnnotations<?> annotated) {
        return annotated.tryGetAnnotationOfType(ResponseStatus.class)
                .map(status -> status.value() == HttpStatus.FORBIDDEN || status.code() == HttpStatus.FORBIDDEN)
                .orElse(false);
    }

    private static String domainOf(String packageName) {
        String prefix = "kr.moadream.";
        if (!packageName.startsWith(prefix)) {
            return null;
        }
        String rest = packageName.substring(prefix.length());
        int dot = rest.indexOf('.');
        return dot < 0 ? rest : rest.substring(0, dot);
    }

    /** java.time 타입의 now(..) 중 Clock 을 받지 않는 것. */
    private static DescribedPredicate<JavaMethodCall> nowWithoutClock() {
        return DescribedPredicate.describe("Clock 을 받지 않는 java.time 의 now(..)", call -> {
            List<JavaClass> params = call.getTarget().getRawParameterTypes();
            return call.getName().equals("now")
                    && call.getTargetOwner().getPackageName().equals("java.time")
                    && !(params.size() == 1 && params.get(0).isEquivalentTo(Clock.class));
        });
    }

    private static DescribedPredicate<JavaField> persistentEnumFields() {
        return DescribedPredicate.describe("엔티티·임베더블의 enum 필드", field -> field.getRawType().isEnum()
                && !field.getModifiers().contains(JavaModifier.STATIC)
                && !field.isAnnotatedWith(Transient.class)
                && (field.getOwner().isAnnotatedWith(Entity.class)
                || field.getOwner().isAnnotatedWith(Embeddable.class)
                || field.getOwner().isAnnotatedWith(MappedSuperclass.class)));
    }

    private static ArchCondition<JavaField> beEnumeratedAsString() {
        return ArchCondition.from(DescribedPredicate.describe("@Enumerated(EnumType.STRING) 이 붙어 있다",
                field -> field.tryGetAnnotationOfType(Enumerated.class)
                        .map(enumerated -> enumerated.value() == EnumType.STRING)
                        .orElse(false)));
    }
}
