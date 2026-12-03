package io.github.yoshidajunpei.touki.config;

import io.github.yoshidajunpei.touki.domain.AppUser;
import io.github.yoshidajunpei.touki.domain.CaseFile;
import io.github.yoshidajunpei.touki.domain.CaseStatus;
import io.github.yoshidajunpei.touki.domain.CaseType;
import io.github.yoshidajunpei.touki.domain.Role;
import io.github.yoshidajunpei.touki.repository.AppUserRepository;
import io.github.yoshidajunpei.touki.repository.CaseFileRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * デモ用のユーザーと案件を投入する。app.seed-demo-data=true かつデータが空のときだけ動く。
 * 日付は起動日を基準に作るので、いつ起動しても「期限が近い案件」が表示される。
 * 登場する人名・会社名はすべて架空のもの。
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);
    static final String DEMO_PASSWORD = "password";

    private final AppUserRepository userRepository;
    private final CaseFileRepository caseRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DemoDataLoader(AppUserRepository userRepository, CaseFileRepository caseRepository,
                          PasswordEncoder passwordEncoder, Clock clock) {
        this.userRepository = userRepository;
        this.caseRepository = caseRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /**
     * @param received       受任日（今日から何日前か）
     * @param knownOrDue     相続登記: 相続を知った日（何日前か）／それ以外: 期限（何日後か。null なら期限なし）
     * @param collected      回収済みにする書類の数（-1 ですべて）
     */
    private record Seed(CaseType type, String title, String client, int assignee, int received,
                        Integer knownOrDue, CaseStatus status, int collected) {
    }

    private static final List<Seed> SEEDS = List.of(
            new Seed(CaseType.INHERITANCE, "亡父名義の自宅土地建物の相続登記", "青木 健一", 0, 40, 1085, CaseStatus.COLLECTING, 5),
            new Seed(CaseType.INHERITANCE, "祖母名義の山林の相続登記", "石川 美咲", 1, 120, 1092, CaseStatus.COLLECTING, 2),
            new Seed(CaseType.INHERITANCE, "亡母名義のマンションの相続登記", "上田 浩二", 0, 25, 1070, CaseStatus.PREPARING, -1),
            new Seed(CaseType.INHERITANCE, "数次相続による農地の名義変更", "江藤 由美", 1, 200, 1100, CaseStatus.COLLECTING, 3),
            new Seed(CaseType.INHERITANCE, "亡夫名義の自宅の相続登記", "大野 真理子", 0, 10, 300, CaseStatus.RECEIVED, 0),
            new Seed(CaseType.INHERITANCE, "兄弟3名での遺産分割による相続登記", "加藤 誠", 1, 60, 500, CaseStatus.COLLECTING, 4),
            new Seed(CaseType.INHERITANCE, "亡父名義の駐車場用地の相続登記", "木村 隆", 0, 90, 700, CaseStatus.FILED, -1),
            new Seed(CaseType.INHERITANCE, "未登記建物を含む相続登記", "久保 千尋", 1, 15, 1050, CaseStatus.RECEIVED, 0),
            new Seed(CaseType.INHERITANCE, "亡祖父名義の宅地の相続登記", "小林 敏夫", 0, 150, 900, CaseStatus.COMPLETED, -1),
            new Seed(CaseType.SALE, "中古戸建の売買による所有権移転", "斎藤 翔太", 0, 12, 9, CaseStatus.PREPARING, 5),
            new Seed(CaseType.SALE, "分譲マンション売買の決済立会い", "清水 彩", 1, 20, 21, CaseStatus.COLLECTING, 3),
            new Seed(CaseType.SALE, "事業用土地の売買", "株式会社みどり開発", 0, 5, 45, CaseStatus.RECEIVED, 0),
            new Seed(CaseType.SALE, "親族間売買による所有権移転", "鈴木 一也", 1, 70, null, CaseStatus.COMPLETED, -1),
            new Seed(CaseType.MORTGAGE_CANCEL, "住宅ローン完済による抵当権抹消", "田中 直樹", 1, 8, 12, CaseStatus.COLLECTING, 2),
            new Seed(CaseType.MORTGAGE_CANCEL, "借換えに伴う抵当権抹消", "千葉 恵", 0, 30, 3, CaseStatus.PREPARING, -1),
            new Seed(CaseType.MORTGAGE_CANCEL, "古い抵当権（休眠担保権）の抹消", "辻 和夫", 1, 45, null, CaseStatus.COLLECTING, 1),
            new Seed(CaseType.MORTGAGE_SET, "住宅ローン借換えによる抵当権設定", "千葉 恵", 0, 30, 3, CaseStatus.PREPARING, 4),
            new Seed(CaseType.MORTGAGE_SET, "事業資金借入れに伴う抵当権設定", "有限会社ひかり商店", 1, 18, 25, CaseStatus.COLLECTING, 2),
            new Seed(CaseType.COMPANY_FORMATION, "合同会社の設立登記", "中村 悠", 0, 14, 10, CaseStatus.COLLECTING, 3),
            new Seed(CaseType.COMPANY_FORMATION, "株式会社の設立登記（発起設立）", "西田 涼子", 1, 50, null, CaseStatus.COMPLETED, -1),
            new Seed(CaseType.OFFICER_CHANGE, "取締役の任期満了による重任登記", "株式会社なごみ食品", 0, 22, -4, CaseStatus.COLLECTING, 3),
            new Seed(CaseType.OFFICER_CHANGE, "代表取締役の交代", "株式会社さくら工務店", 1, 9, 13, CaseStatus.PREPARING, -1),
            new Seed(CaseType.OFFICER_CHANGE, "監査役の辞任・就任", "株式会社ほしぞら", 0, 35, null, CaseStatus.FILED, -1)
    );

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }
        String encoded = passwordEncoder.encode(DEMO_PASSWORD);
        List<AppUser> users = userRepository.saveAll(List.of(
                new AppUser("shihoshoshi", encoded, "山本 一郎", Role.SCRIVENER),
                new AppUser("jimuin", encoded, "佐藤 花子", Role.CLERK)));

        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock);
        String prefix = today.getYear() + "-";
        int seq = 1;
        for (Seed s : SEEDS) {
            AppUser assignee = users.get(s.assignee());
            boolean inheritance = s.type() == CaseType.INHERITANCE;
            LocalDate known = inheritance ? today.minusDays(s.knownOrDue()) : null;
            LocalDate due = !inheritance && s.knownOrDue() != null ? today.plusDays(s.knownOrDue()) : null;

            CaseFile c = CaseFile.open(prefix + String.format("%04d", seq++), s.type(), s.title(), s.client(),
                    assignee, today.minusDays(s.received()), known, due, null, assignee.getUsername(),
                    now.minusDays(s.received()));

            int collect = s.collected() < 0 ? c.getDocuments().size() : s.collected();
            c.getDocuments().stream().limit(collect).forEach(d -> d.markCollected(today.minusDays(1)));

            for (CaseStatus step : CaseStatus.values()) {
                if (step.ordinal() > s.status().ordinal()) {
                    break;
                }
                c.changeStatus(step, assignee.getUsername(),
                        now.minusDays(Math.max(0, s.received() - step.ordinal() * 3L)));
            }
            caseRepository.save(c);
        }
        log.info("デモデータを投入しました（ユーザー {} 名、案件 {} 件）", users.size(), SEEDS.size());
    }
}
