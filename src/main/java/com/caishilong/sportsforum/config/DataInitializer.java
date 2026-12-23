package com.caishilong.sportsforum.config;

import com.caishilong.sportsforum.entity.*;
import com.caishilong.sportsforum.repository.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@Profile("!test")
public class DataInitializer implements ApplicationRunner {
    private static final Map<String, String> SECTION_IMAGES = new LinkedHashMap<>();
    static {
        SECTION_IMAGES.put("篮球", "basketball");
        SECTION_IMAGES.put("足球", "football");
        SECTION_IMAGES.put("跑步", "running");
        SECTION_IMAGES.put("健身训练", "gym");
        SECTION_IMAGES.put("羽毛球", "badminton");
        SECTION_IMAGES.put("乒乓球", "tabletennis");
        SECTION_IMAGES.put("游泳", "swimming");
        SECTION_IMAGES.put("排球", "volleyball");
        SECTION_IMAGES.put("网球", "tennis");
        SECTION_IMAGES.put("骑行", "cycling");
        SECTION_IMAGES.put("瑜伽", "yoga");
        SECTION_IMAGES.put("徒步登山", "hiking");
    }

    private final SectionRepository sectionRepository;
    private final UserAccountRepository userRepository;
    private final PostRepository postRepository;
    private final PostImageRepository postImageRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(SectionRepository sectionRepository, UserAccountRepository userRepository,
                           PostRepository postRepository, PostImageRepository postImageRepository,
                           PasswordEncoder passwordEncoder) {
        this.sectionRepository = sectionRepository;
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.postImageRepository = postImageRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (Map.Entry<String, String> entry : sectionDescriptions().entrySet()) {
            sectionRepository.findByName(entry.getKey())
                .orElseGet(() -> sectionRepository.save(new Section(entry.getKey(), entry.getValue(),
                    sportType(entry.getKey()), sortOrder(entry.getKey()))));
        }
        if (userRepository.count() == 0) {
            userRepository.save(new UserAccount("admin",
                passwordEncoder.encode("admin123"), "系统管理员", Role.ADMIN));
            userRepository.save(new UserAccount("user",
                passwordEncoder.encode("user123"), "体育爱好者", Role.MEMBER));
        }
        UserAccount author = userRepository.findByUsername("user").orElseThrow();
        for (Section section : sectionRepository.findAllByOrderBySortOrderAsc()) {
            if (postRepository.countBySection_Id(section.getId()) == 0) {
                Post post = new Post(author, section, sampleTitle(section.getName()), sampleContent(section),
                    section.getSportType());
                post.publish();
                if ("篮球".equals(section.getName())) {
                    post.setPinned(true);
                    post.setFeatured(true);
                }
                postRepository.save(post);
                attachSectionImage(post, section);
            } else {
                postRepository.findByTitleAndSection_Id(sampleTitle(section.getName()), section.getId())
                    .filter(post -> postImageRepository.countByPostId(post.getId()) == 0)
                    .ifPresent(post -> attachSectionImage(post, section));
            }
        }
    }

    private void attachSectionImage(Post post, Section section) {
        String slug = SECTION_IMAGES.get(section.getName());
        if (slug == null) return;
        postImageRepository.save(new PostImage(post, "/images/sections/" + slug + ".jpg",
            section.getName() + "配图", 1, 0));
    }

    private Map<String, String> sectionDescriptions() {
        Map<String, String> sections = new LinkedHashMap<>();
        sections.put("篮球", "赛事复盘、战术与球星讨论");
        sections.put("足球", "比赛分析、球队与规则讨论");
        sections.put("跑步", "训练计划、马拉松与跑步装备");
        sections.put("健身训练", "力量训练、减脂与饮食记录");
        sections.put("羽毛球", "步法、球技、比赛与装备交流");
        sections.put("乒乓球", "技术动作、器材与赛事讨论");
        sections.put("游泳", "泳姿训练、公开水域与装备交流");
        sections.put("排球", "排球技术、战术与业余比赛");
        sections.put("网球", "击球技术、比赛与球拍装备");
        sections.put("骑行", "公路骑行、山地车与路线分享");
        sections.put("瑜伽", "体式练习、柔韧训练与身心放松");
        sections.put("徒步登山", "徒步路线、登山经验与户外安全");
        return sections;
    }

    private String sportType(String sectionName) {
        return switch (sectionName) {
            case "健身训练" -> "健身";
            case "徒步登山" -> "徒步";
            default -> sectionName;
        };
    }

    private int sortOrder(String sectionName) {
        int index = 1;
        for (String name : SECTION_IMAGES.keySet()) {
            if (name.equals(sectionName)) return index;
            index++;
        }
        return index;
    }

    private String sampleTitle(String sectionName) {
        return switch (sectionName) {
            case "篮球" -> "欢迎来到体育论坛";
            case "足球" -> "业余球队如何提高定位球防守效率";
            case "跑步" -> "半程马拉松赛前两周训练安排";
            case "健身训练" -> "新手力量训练的一周计划";
            case "羽毛球" -> "启动步与回位如何连贯练习";
            case "乒乓球" -> "正手攻球容易忽略的三个细节";
            case "游泳" -> "自由泳换气训练经验分享";
            case "排球" -> "业余排球一传站位讨论";
            case "网球" -> "正手击球如何保持击球点稳定";
            case "骑行" -> "周末50公里骑行路线与装备";
            case "瑜伽" -> "适合初学者的晨练拉伸组合";
            case "徒步登山" -> "新手徒步需要准备哪些装备";
            default -> sectionName + "经验交流帖";
        };
    }

    private String sampleContent(Section section) {
        return "欢迎进入" + section.getName() + "板块。本帖用于分享" + section.getDescription()
            + "相关的经验与问题。\n"
            + "下面的图片是本板块的主题配图，方便大家快速识别板块内容。发帖时可以按段落插入自己的图片，"
            + "每篇帖子最多6张，单张不超过5MB。\n"
            + "交流请围绕运动事实与训练经验，友善讨论，避免人身攻击与广告内容。";
    }
}