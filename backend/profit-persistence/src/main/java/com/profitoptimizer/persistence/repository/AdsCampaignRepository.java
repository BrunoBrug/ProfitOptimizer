package com.profitoptimizer.persistence.repository;

import com.profitoptimizer.persistence.entity.AdsCampaign;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AdsCampaignRepository extends JpaRepository<AdsCampaign, Long> {
    List<AdsCampaign> findByAdsAccountId(Long adsAccountId);
}
