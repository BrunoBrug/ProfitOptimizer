package com.profitoptimizer.api.service;

import com.profitoptimizer.persistence.entity.*;
import com.profitoptimizer.persistence.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
public class MockSeedService {

    private static final Logger log = LoggerFactory.getLogger(MockSeedService.class);
    private static final long SEED = 42L;

    private final OrganizationRepository orgRepo;
    private final UserRepository userRepo;
    private final OrganizationMemberRepository memberRepo;
    private final IntegrationRepository integrationRepo;
    private final StoreRepository storeRepo;
    private final ProductRepository productRepo;
    private final ProductVariantRepository variantRepo;
    private final ProductCostRepository costRepo;
    private final ProductFeesRepository feesRepo;
    private final TaxRuleRepository taxRepo;
    private final AdsAccountRepository adsAccountRepo;
    private final AdsCampaignRepository campaignRepo;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;

    public MockSeedService(OrganizationRepository orgRepo,
                           UserRepository userRepo,
                           OrganizationMemberRepository memberRepo,
                           IntegrationRepository integrationRepo,
                           StoreRepository storeRepo,
                           ProductRepository productRepo,
                           ProductVariantRepository variantRepo,
                           ProductCostRepository costRepo,
                           ProductFeesRepository feesRepo,
                           TaxRuleRepository taxRepo,
                           AdsAccountRepository adsAccountRepo,
                           AdsCampaignRepository campaignRepo,
                           JdbcTemplate jdbc,
                           PasswordEncoder encoder) {
        this.orgRepo = orgRepo;
        this.userRepo = userRepo;
        this.memberRepo = memberRepo;
        this.integrationRepo = integrationRepo;
        this.storeRepo = storeRepo;
        this.productRepo = productRepo;
        this.variantRepo = variantRepo;
        this.costRepo = costRepo;
        this.feesRepo = feesRepo;
        this.taxRepo = taxRepo;
        this.adsAccountRepo = adsAccountRepo;
        this.campaignRepo = campaignRepo;
        this.jdbc = jdbc;
        this.encoder = encoder;
    }

    @Transactional
    public Long ensureDemoOrg() {
        return orgRepo.findByName("Demo Organization")
            .map(Organization::getId)
            .orElseGet(() -> {
                Organization org = new Organization();
                org.setName("Demo Organization");
                org.setPlanTier("starter");
                Organization saved = orgRepo.save(org);

                User user = new User();
                user.setEmail("demo@profitoptimizer.com");
                user.setPasswordHash(encoder.encode("Demo@1234"));
                user.setName("Demo User");
                User savedUser = userRepo.save(user);

                OrganizationMember member = new OrganizationMember();
                member.setOrgId(saved.getId());
                member.setUserId(savedUser.getId());
                member.setRole(OrganizationMember.Role.owner);
                memberRepo.save(member);

                log.info("Created demo org id={}, user=demo@profitoptimizer.com / Demo@1234", saved.getId());
                return saved.getId();
            });
    }

    public boolean isAlreadySeeded(Long orgId) {
        Integer count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM sales_order_items WHERE org_id = ?",
            Integer.class, orgId);
        return count != null && count > 0;
    }

    @Transactional
    public void seed(Long orgId) {
        log.info("Seeding mock data for org={}", orgId);
        Random rng = new Random(SEED);
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(89);

        // Integration + store
        Integration integration = new Integration();
        integration.setOrgId(orgId);
        integration.setProvider("mock");
        integration.setStatus("active");
        Integration savedIntegration = integrationRepo.save(integration);

        Store store = new Store();
        store.setOrgId(orgId);
        store.setIntegrationId(savedIntegration.getId());
        store.setDomain("demo-store.myshopify.com");
        Store savedStore = storeRepo.save(store);

        // Fees + tax
        ProductFees fees = new ProductFees();
        fees.setOrgId(orgId);
        fees.setGatewayFeePct(new BigDecimal("0.0300"));
        fees.setPlatformFeePct(new BigDecimal("0.0200"));
        fees.setEffectiveFrom(startDate.minusDays(1));
        feesRepo.save(fees);

        TaxRule tax = new TaxRule();
        tax.setOrgId(orgId);
        tax.setAliquotaPct(new BigDecimal("0.0800"));
        tax.setEffectiveFrom(startDate.minusDays(1));
        taxRepo.save(tax);

        // Ads account
        AdsAccount adsAccount = new AdsAccount();
        adsAccount.setIntegrationId(savedIntegration.getId());
        adsAccount.setCustomerId("123-456-7890");
        AdsAccount savedAdsAccount = adsAccountRepo.save(adsAccount);

        // Products data: title, category, price, cost_pct, isLoss
        Object[][] products = {
            {"Camiseta Premium Algodão", "Vestuário",     89.90,  0.35, false},
            {"Tênis Running Pro",        "Calçados",     349.90,  0.40, false},
            {"Mochila Urbana 30L",       "Acessórios",   199.90,  0.38, false},
            {"Fone Bluetooth ANC",       "Eletrônicos",  499.90,  0.45, false},
            {"Whey Protein 1kg",         "Suplementos",   89.90,  0.90, true},
        };

        List<Long> variantIds = new ArrayList<>();

        for (Object[] pd : products) {
            String title    = (String) pd[0];
            String category = (String) pd[1];
            double price    = (Double) pd[2];
            double costPct  = (Double) pd[3];
            boolean isLoss  = (Boolean) pd[4];

            Product product = new Product();
            product.setStoreId(savedStore.getId());
            product.setTitle(title);
            product.setCategory(category);
            Product savedProduct = productRepo.save(product);

            AdsCampaign campaign = new AdsCampaign();
            campaign.setAdsAccountId(savedAdsAccount.getId());
            campaign.setName("Shopping — " + title);
            campaign.setBudgetMicros(50_000_000L);
            AdsCampaign savedCampaign = campaignRepo.save(campaign);

            // 2 variants per product
            for (int v = 1; v <= 2; v++) {
                String[] sizes = {"P", "M", "G", "GG", "Único"};
                String size = (v == 1) ? sizes[0] : sizes[1];

                ProductVariant variant = new ProductVariant();
                variant.setProductId(savedProduct.getId());
                variant.setSku(title.substring(0, 3).toUpperCase().replace(" ", "") + "-" + size);
                variant.setPrice(BigDecimal.valueOf(price));
                ProductVariant savedVariant = variantRepo.save(variant);

                ProductCost cost = new ProductCost();
                cost.setVariantId(savedVariant.getId());
                cost.setEffectiveFrom(startDate.minusDays(1));
                cost.setCostUnit(BigDecimal.valueOf(price * costPct).setScale(2, java.math.RoundingMode.HALF_UP));
                cost.setSource("mock");
                costRepo.save(cost);

                variantIds.add(savedVariant.getId());

                // Seed 90 days of ads + sales
                for (int d = 0; d < 90; d++) {
                    LocalDate day = startDate.plusDays(d);

                    // ads_daily_metrics — insert via jdbc (bypass composite-key JPA complexity)
                    long costMicros;
                    if (isLoss) {
                        costMicros = (long)((120_000 + rng.nextInt(60_000)) * 1000L);
                    } else {
                        costMicros = (long)((30_000 + rng.nextInt(120_000)) * 1000L);
                    }
                    jdbc.update("""
                        INSERT INTO ads_daily_metrics
                            (day, org_id, campaign_id, variant_id, impressions, clicks, cost_micros)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT (day, variant_id) DO NOTHING
                        """,
                        day, orgId, savedCampaign.getId(), savedVariant.getId(),
                        1000 + rng.nextInt(9000),
                        10 + rng.nextInt(200),
                        costMicros);

                    // sales_order_items — insert via jdbc
                    int salesCount = isLoss ? 1 + rng.nextInt(2) : 2 + rng.nextInt(7);
                    for (int s = 0; s < salesCount; s++) {
                        int qty = 1 + rng.nextInt(3);
                        jdbc.update("""
                            INSERT INTO sales_order_items
                                (order_date, org_id, variant_id, qty, unit_price, unit_cost_snapshot, discount)
                            VALUES (?, ?, ?, ?, ?, ?, ?)
                            """,
                            day, orgId, savedVariant.getId(),
                            qty,
                            price,
                            price * costPct,
                            0.0);
                    }
                }
            }
        }

        log.info("Mock seed complete: {} variants, 90 days each", variantIds.size());
    }
}
