package org.com.i18n

interface RoomifyStrings {
    val appName: String
    val explore: String
    val dashboard: String
    val savedRooms: String
    val myBookings: String
    val messages: String
    val ownerDashboard: String
    val postARoom: String
    val adminPanel: String
    val account: String
    val search: String
    val filters: String
    val profile: String
    val logout: String
    val loginRegister: String
    val searchPlaceholder: String
    val monthlyRent: String
    val beds: String
    val baths: String
    val area: String
    val available: String
    val pending: String
    val rented: String
    val propertyDetails: String
    val contactOwner: String
    val success: String
    val failure: String
    val language: String
    val selectLanguage: String
    val tagline: String
    val loading: String
    val listYourProperty: String
    val fillDetailsToGetStarted: String
    val ownerInformation: String
    val propertyLocation: String
    val basicInformation: String
    val amenities: String
    val rulesAndContact: String
    val media: String
    val addPhotos: String
    val video: String
    val contract: String
    val postProperty: String
    val ownerFullName: String
    val mapLocation: String
    val enterManually: String
    val streetAddress: String
    val latitude: String
    val longitude: String
    val useCurrentLocation: String
    val searchAndShowOnMap: String
    val propertyTitle: String
    val description: String
    val price: String
    val propertyType: String
    val rooms: String
    val bathrooms: String
    val houseRulesOptional: String
    val phoneNumber: String
    val emailAddressOptional: String
    val postingYourProperty: String
    val mySearches: String
    val imageUnavailable: String
    val noPropertyImages: String
    val noMatchingProperties: String
    fun noMatchingPropertiesIn(area: String): String
    val invalidCoordinatesWarning: String

    // Auth & Onboarding
    val welcomeBack: String
    val signInToAccount: String
    val emailAddress: String
    val email: String
    val password: String
    val confirmPassword: String
    val forgotPassword: String
    val forgot: String
    val login: String
    val signIn: String
    val or: String
    val continueWithGoogle: String
    val guest: String
    val signUp: String
    val back: String
    val findYourNextHome: String
    val enterDetailsToContinue: String
    val createAccount: String
    val joinRoomify: String
    val fullName: String
    val confirmYourPassword: String
    val registering: String
    val alreadyHaveAccount: String
    val selectYourRole: String
    val iAmTenant: String
    val iAmOwner: String
    val iAmDalali: String
    val tenantRole: String
    val ownerRole: String
    val dalaliRole: String
    val welcomeToRoomify: String
    val chooseHowToContinue: String
    val propertyOwner: String
    val dalaliAgent: String
    val authorizeSupportiveAgent: String
    val addSupportiveAgentDetails: String
    val agentNamePrompt: String
    val agentPhonePrompt: String
    val agentPasswordPrompt: String
    val operatingAreaPrompt: String
    val assignToProperties: String
    val authorizedAgents: String
    val suspendAccess: String
    val restoreAccess: String
    val revokeAccess: String
    val permissions: String
    val manageViewingRequests: String
    val coordinateBookings: String

    // Sidebar & Preferences & Navigation
    val myDashboard: String
    val overview: String
    val favourites: String
    val management: String
    val dalaliTools: String
    val administration: String
    val nearbyMe: String
    val preferences: String
    val location: String
    val whatAreYouLookingFor: String
    val maxBudget: String
    val status: String
    val singleRoom: String
    val selfContained: String
    val apartment: String
    val house: String
    val officeFrame: String
    val applyFilter: String
    val clearFilter: String
    val clearFilters: String
    val noPropertiesFound: String
    val tryChangingFilters: String
    val furnitureHub: String
    val furnishYourSpace: String
    val accountSettings: String
    val yourLivingSpacePartner: String

    // Market Map Strings
    val marketMapTitle: String
    val marketMapSubtitle: String
    val marketMapFilters: String
    val listingType: String
    val products: String
    val shops: String
    val craftsmenAndServices: String
    val categoryProductService: String
    val areaLocation: String
    val minBudget: String
    val verifiedSellersOnly: String
    val sponsoredOnly: String
    val applyMarketFilters: String
    val noMarketResults: String
    val tryChangingMarketFilters: String
    val upfrontRentLabel: String

    // Profile & Settings
    val accountDetails: String
    val editProfileInfo: String
    val namePhoneBio: String
    val securitySettings: String
    val changePassword: String
    val helpSupport: String
    val editProfile: String
    val saveChanges: String
    val cancel: String
    val bio: String
    val role: String

    // Property & Booking & Chat
    val bookNow: String
    val amenitiesAndFeatures: String
    val houseRules: String
    val reviews: String
    val ratings: String
    val writeAReview: String
    val share: String
    val save: String
    val unsave: String
    val bookingDetails: String
    val moveInDate: String
    val duration: String
    val months: String
    val totalAmount: String
    val confirmBooking: String
    val typeMessage: String
    val send: String

    // Furniture & Shops & AI Planner
    val furnitureCatalog: String
    val postFurniture: String
    val postShop: String
    val spacePlanner: String
    val aiRoomArranger: String
    val arrangeRoom: String
    val dimensions: String
    val itemTitle: String
    val category: String

    // Categories taxonomy
    val catAll: String
    val catFurniture: String
    val catDecor: String
    val catPlants: String
    val catLighting: String
    val catHomeAppliances: String
    val catBedsMattresses: String
    val catSofasSeating: String
    val catTablesDesks: String
    val catWardrobesStorage: String
    val catWardrobesTablesDesks: String
    val catCurtainsCarpets: String
    val catKitchenware: String
    val catBathroomSanitary: String
    val catElectronicsAppliances: String
    val catOfficeWorkspace: String
    val catOfficeFrameSetup: String
    val catCraftsmenServices: String

    // Dashboard & Analytics & Actions
    val totalRevenue: String
    val activeListings: String
    val totalTenants: String
    val totalBookings: String
    val recentActivity: String
    val viewAll: String
    val action: String
    val approve: String
    val reject: String
    val delete: String
    val edit: String
    val all: String

    val selectPropertyLocation: String
    val myCurrentLocation: String
    val confirmLocation: String
    val noLocationSelected: String
    val resolvingLocation: String
    val locationResolved: String
    val couldNotResolvePlaceName: String
    val gpsUnavailable: String
    val distanceToMainRoad: String
    val roadside: String
    val sharedFacilities: String
    val roomConditionTags: String
    val tiledFloor: String
    val ceilingFan: String
    val goodVentilation: String
    val basicUnfurnished: String
    val totalUpfrontRent: String
    val monthlyRentLabel: String
    val photosUploadedLabel: String
    val videoUploadedLabel: String
    val contractUploadedLabel: String
    val replaceLabel: String
    val removeLabel: String
    val viewLabel: String
    val summaryOfListing: String
    val verifiedConfirmed: String
    val notConfirmed: String

    // Fundi Service Requests
    val findFundiTitle: String
    val findFundiSubtitle: String
    val myServiceRequests: String
    val myServiceRequestsSubtitle: String
    val incomingServiceRequests: String
    val requestService: String
    val quickRequestTitle: String
    val quickRequestDesc: String
    val sendQuickRequest: String
    val serviceCategoryPlumber: String
    val serviceCategoryElectrician: String
    val serviceCategoryCarpenter: String
    val serviceCategoryPainter: String
    val serviceCategoryDecor: String
    val verifiedFundisOnly: String
    val jobDescriptionLabel: String
    val jobAddressLabel: String
    val preferredDateLabel: String
    val optionalBudgetLabel: String
    val attachJobPhotos: String
    val submitServiceRequest: String
    val noFundisFoundTitle: String
    val noFundisFoundSubtitle: String
    val noRequestsFoundTitle: String
    val noRequestsFoundSubtitle: String
    val acceptRequest: String
    val declineRequest: String
    val counterOfferLabel: String
    val startJobLabel: String
    val completeJobLabel: String
    val cancelRequestLabel: String
    val confirmCompletionLabel: String
    val rateFundiLabel: String
    val agreedPriceLabel: String
    val quotedPriceLabel: String
    val rateCardsLabel: String
    val chatWithFundi: String
    val statusRequested: String
    val statusAccepted: String
    val statusInProgress: String
    val statusCompleted: String
    val statusDeclined: String
    val statusCancelled: String
    val dismissLabel: String

    // Property Posting Wizard (Phase 7)
    val postChooseTypeTitle: String
    val postChooseTypeSubtitle: String
    val postOneRoomTitle: String
    val postOneRoomExample: String
    val postBuildingTitle: String
    val postBuildingExample: String
    val postStepBasics: String
    val postStepBasicsSubtitle: String
    val postStepPhotos: String
    val postStepPhotosSubtitle: String
    val postStepReviewPublish: String
    val postStepReviewSubtitle: String
    val moreDetailsOptional: String
    val moreDetailsHint: String
    val contactPhoneRequiredLabel: String
    val contactPhonePlaceholder: String
    val minPhotosRequirement: String
    val coverPhotoBadge: String
    val setAsCoverLabel: String
    val addMorePhotosLabel: String
    val optionalExtrasLabel: String
    val livePreviewTitle: String
    val publishSummaryTitle: String
    val photosCountLabel: String
    val errCategoryRequired: String
    val errRentRequired: String
    val errAdvanceRequired: String
    val errRegionRequired: String
    val errDistrictRequired: String
    val errMtaaRequired: String
    val errMapLocationRequired: String
    val pinLocationOnMapLabel: String
    val changeMapPinLabel: String
    val locationPinnedBadge: String
    val tapToPinOnMapSubtitle: String
    val errPhoneRequired: String
    val errViewingFeeRequired: String
    val errMinPhotosRequired: String
    val errOwnerAuthRequired: String

    // Building Flow (Phase 7 Step 2)
    val postBuildingStep1Title: String
    val postBuildingStep1Subtitle: String
    val postBuildingStep2Title: String
    val postBuildingStep2Subtitle: String
    val postBuildingStep3Title: String
    val postBuildingStep3Subtitle: String
    val postBuildingStep4Title: String
    val postBuildingStep4Subtitle: String
    val buildingNameLabel: String
    val buildingNamePlaceholder: String
    val numberOfFloorsLabel: String
    val floorLabel: String
    val allFloorsLabel: String
    val unitPrefixLabel: String
    val unitPrefixPlaceholder: String
    val copyFloor1ToAllLabel: String
    val addRoomTypeLabel: String
    val roomCountLabel: String
    val unitTableTitle: String
    val unitTableSubtitle: String
    val bulkEditLabel: String
    val applyToSelectedLabel: String
    val selectAllLabel: String
    val clearSelectionLabel: String
    val detailsPerTypeTitle: String
    val detailsPerTypeSubtitle: String
    val floorsCountLabel: String
    val unitsCountLabel: String
    val errBuildingNameRequired: String
    val errFloorsRequired: String
    val errBuildingUnitsRequired: String
    val errFloorRentRequired: String

    // Media Attachment & Draft Retry (Phase 7 Step 3)
    val draftSavedRetryTitle: String
    val draftSavedRetrySubtitle: String
    val retryUploadPublishLabel: String
    val uploadProgressTitle: String
    val uploadStatePending: String
    val uploadStateUploading: String
    val uploadStateDone: String
    val uploadStateFailed: String
    val extraUnitPhotosLabel: String
    val buildingSharedPhotosNote: String

    // Property Posting Wizard Full Strings & Validation (Phase 7 Step 4)
    val wizardContinue: String
    val wizardSaveDraft: String
    val wizardDraftShort: String
    val wizardPublishListing: String
    val wizardPublishShort: String
    val wizardRetryShort: String
    val wizardSubmitting: String
    val wizardSavingShort: String
    val wizardUploadingMedia: String
    val wizardGoToDashboard: String
    val wizardSuccessTitle: String
    val wizardSuccessDefaultMessage: String
    val wizardDeleteLabel: String
    val step1CategoryTitle: String
    val step1CategorySubtitle: String
    val step2RentAdvanceTitle: String
    val step2RentAdvanceSubtitle: String
    val monthlyRentRequiredLabel: String
    val advanceDurationLabel: String
    val rentAdvancePeriodLabel: String
    val advance1Month: String
    val advance3Months: String
    val advance6Months: String
    val advance12Months: String
    val advanceCustom: String
    val customAdvanceMonthsLabel: String
    val step3LocationPhoneTitle: String
    val contactPhoneHelper: String
    val listingTitleOptionalLabel: String
    val shortDescriptionOptionalLabel: String
    val buildingDescriptionOptionalLabel: String
    val distanceFromRoadLabel: String
    val viewingFeeLabel: String
    val viewingFeeFree: String
    val viewingFeePaid: String
    val viewingFeeFreeDirect: String
    val viewingFeeAmountLabel: String
    val viewingFeeQuestionTitle: String
    val viewingFeeQuestionSubtitle: String
    val buildingOptionalDetailsSubtitle: String
    val optionalMediaSubtitle: String
    val addVideoButton: String
    val addLeaseContractButton: String
    val livePreviewSingleSubtitle: String
    val livePreviewBuildingSubtitle: String
    val newBuildingPlaceholder: String
    val ownerAuthorizationCheckbox: String
    val buildingComplexLabel: String
    val singleRoomListingLabel: String
    val summaryPropertyType: String
    val summaryLocation: String
    val summaryRoadDistance: String
    val summaryAdvanceDuration: String
    val summaryViewingFee: String
    val summaryOwnerAuth: String
    val summaryAuthorized: String
    val summaryNotConfirmed: String
    val editUnitTitlePrefix: String
    val unitLabelField: String
    val monthlyRentTzsLabel: String
    val advanceMonthsField: String
    val availabilityStatusLabel: String
    val saveUnitChangesLabel: String
    val searchUnitPlaceholder: String
    val newRentTzsLabel: String
    val changeTypeLabel: String
    val noMatchingUnitsMessage: String
    val sharedAmenitiesOptionalLabel: String
    val selectOptionalRoomFeaturesHint: String
    val constraintSharedToiletTitle: String
    val constraintSharedToiletSubtitle: String
    val constraintElectricityTitle: String
    val constraintElectricitySubtitle: String
    val constraintGateCurfewTitle: String
    val constraintGateCurfewSubtitle: String
    val constraintWaterSourceTitle: String
    val constraintWaterSourceSubtitle: String
    val constraintLandlordResidentTitle: String
    val constraintLandlordResidentSubtitle: String
    val constraintIndependentLukuTitle: String
    val constraintIndependentLukuSubtitle: String
    val constraintTilesGypsumTitle: String
    val constraintTilesGypsumSubtitle: String
    val constraintWardrobeTitle: String
    val constraintWardrobeSubtitle: String
    val constraintWaterBackupTitle: String
    val constraintWaterBackupSubtitle: String
    val constraintFencedTitle: String
    val constraintFencedSubtitle: String
    val constraintParkingTitle: String
    val constraintParkingSubtitle: String
    val constraintSeparateKitchenTitle: String
    val constraintSeparateKitchenSubtitle: String
    val constraintToiletsCountTitle: String
    val constraintToiletsCountSubtitle: String
    val constraintBedroomsTitle: String
    val constraintBedroomsSubtitle: String
    val constraintBathroomsTitle: String
    val constraintBathroomsSubtitle: String
    val constraintMasterBedroomsTitle: String
    val constraintMasterBedroomsSubtitle: String
    val constraintFurnishingTitle: String
    val constraintFurnishingSubtitle: String
    val constraintGeneratorTitle: String
    val constraintGeneratorSubtitle: String
    val constraintAcTitle: String
    val constraintAcSubtitle: String
    val constraintStandaloneTitle: String
    val constraintStandaloneSubtitle: String
    val constraintServantQuarterTitle: String
    val constraintServantQuarterSubtitle: String
    val constraintParkingCapacityTitle: String
    val constraintParkingCapacitySubtitle: String
    val constraintSpaceTypeTitle: String
    val constraintSpaceTypeSubtitle: String
    val constraintElectricityPhaseTitle: String
    val constraintElectricityPhaseSubtitle: String
    val constraintMainRoadTitle: String
    val constraintMainRoadSubtitle: String
    val constraintPrivateToiletTitle: String
    val constraintPrivateToiletSubtitle: String
    val constraintTaxesIncludedTitle: String
    val constraintTaxesIncludedSubtitle: String
    val errFloorCountRequired: String
    val errCompleteStep1: String
    val errCompleteBuildingStep1: String
    val errCompleteBuildingStep2: String
    val errCompleteBuildingStep4: String
    val errSignInToPublish: String
    val errDeletePropertyFailed: String
    val errSaveDraftFailed: String
    val errUnexpectedPublish: String
    val statusSavingDraft: String
    val statusPublishingListing: String
    val statusPublishingBuilding: String
    fun monthsCountText(months: Int): String
    fun advanceMonthsBadge(months: Int): String
    fun appliesOnlyToCategory(category: String): String
    fun statusUploadingPhotos(count: Int, isBuilding: Boolean): String
    fun statusUploadingVideo(percent: Int, isBuilding: Boolean): String
    fun statusUploadingContract(): String
    val yesLabel: String
    val noLabel: String
    val roomSittingRoomLabel: String
    val notSetLabel: String
    val perMonthShort: String
    val reservedLabel: String
    val quickAmenitiesList: List<String>
    val furnishingOptionsList: List<String>
    fun buildingUnitsSummary(count: Int): String
    fun statusUploadingUnitPhotos(unitLabel: String): String

    // Roomify Market Sidebar & Unified Navigation
    val marketTitle: String
    val marketSidebarSubtitle: String
    val marketNavOverview: String
    val marketNavProducts: String
    val marketNavShopsMafundi: String
    val marketNavMap: String
    val marketNavAiVisualizer: String
    val marketNavMyListings: String
    val marketNavSellerWorkspace: String
    val marketNavFundiWorkspace: String
    val marketRoomsHubLabel: String
    val backToRoomsTitle: String
    val backToRoomsSubtitle: String
    val backToDashboard: String
    val marketSidebarEyebrow: String
    val backToOverview: String
    val sellOrRegisterFundiCta: String
    val customerPanel: String
    val dalaliDashboard: String
    val marketLocationPlaceholder: String
    val marketTrustAndDelivery: String
    val marketChipReadyMade: String
    val marketChipCustomFundi: String
    val marketChipUsedMovingOut: String
    val marketChipShops: String
    val marketChipMafundi: String
    val marketChipVerifiedShop: String
    val marketChipFreeDelivery: String
    val marketChipPayOnDelivery: String
    val marketChipInstallments: String
    val marketNearbySubtitle: String
    val marketBudgetShortPlaceholder: String
    val marketResultsSuffix: String
    val marketAvailableSuffix: String
    val marketConnectionIssue: String
    val marketSellShortCta: String
    val marketRefreshCta: String
    val marketPostItemShortCta: String
    val marketEmptyOverviewSubtitle: String
    val marketKitViewItemsCta: String
    val marketKitBuyCta: String
    val marketQuickMap: String
    val marketQuickShops: String
    val marketQuickMafundi: String
    val marketQuickAiVisualizer: String
    val marketMapBackPill: String
    val marketMapErrorTitle: String
    val marketMapErrorSubtitle: String
    val marketMapRetryCta: String
    val marketMapEmptyTitle: String
    val marketMapClearFilterCta: String

    // Market Overview
    val marketHeroBadge: String
    val marketHeroTitle: String
    val marketHeroSubtitle: String
    val marketHeroSearchPlaceholder: String
    val marketSellerSummaryTitle: String
    val marketFeaturedTitle: String
    val marketSponsoredBadge: String
    val marketRecentProductsTitle: String
    val marketMetricYourItems: String
    val marketMetricViews: String
    val marketMetricWhatsApp: String
    val marketMetricCalls: String
    val marketMetricInquiries: String
    val marketStarterPacksTitle: String
    val marketStarterPacksSubtitle: String
    val marketPackSingleRoom: String
    val marketPackSingleRoomDesc: String
    val marketPackSelfContained: String
    val marketPackSelfContainedDesc: String
    val marketPackLivingRoom: String
    val marketPackLivingRoomDesc: String
    val marketPackEstimatedTotal: String
    val marketPackBrowseItems: String

    // Products & Filters
    val marketSearchBarPlaceholder: String
    val clearSearch: String
    val marketSearchProductsPlaceholder: String
    val marketAllAreas: String
    val marketAreaLabel: String
    val marketMinPricePlaceholder: String
    val marketMaxPricePlaceholder: String
    val marketMaxBudgetPlaceholder: String
    val marketSupplyFilterLabel: String
    val marketNoProductsTitle: String
    val marketNoProductsListedYet: String
    val marketNoProductsSubtitle: String
    val marketClearAllFilters: String
    val marketInStockLabel: String
    val marketOutOfStockLabel: String
    fun marketItemsAvailableCount(count: Int): String

    // Supply Types, Pricing Modes, Transport & Trust Badges
    val supplyTypeReadyMade: String
    val supplyTypeCustomFundi: String
    val supplyTypeUsedMovingOut: String
    val priceModeFixed: String
    val priceModeNegotiable: String
    val priceModeStartingFrom: String
    fun formatStartingFrom(formattedAmount: String): String
    val leadTimeLabel: String
    val materialTypeLabel: String
    val transportAndDeliveryTitle: String
    val deliveryFreeBadge: String
    val deliveryBuyerCoversBadge: String
    val assemblyIncludedBadge: String
    val recommendedTransportLabel: String
    val transportBajaji: String
    val transportGuta: String
    val transportKirikuu: String
    val physicalShopVerifiedBadge: String
    val workshopVerifiedShort: String
    val payOnDeliveryBadge: String
    val installmentsAcceptedBadge: String
    val approxDistanceSuffix: String
    val neighborhoodsLabel: String
    val totalPriceLabel: String
    val quantityLabel: String
    val viewDetailsShort: String
    val markSoldLabel: String
    val markAvailableLabel: String
    val chatLabel: String
    val whatsappLabel: String
    val callNowLabel: String
    val openShopLabel: String
    val soldByLabel: String
    val productDescriptionTitle: String
    val tryInRoomAiTitle: String
    fun tryInRoomAiSubtitle(title: String): String
    val catalogTitle: String
    val catalogEmptyTitle: String
    val catalogEmptySubtitle: String
    val viewShopCatalogBtn: String
    val directionsAndMapBtn: String
    val mapUnavailableLabel: String
    val chatWithFundiInApp: String
    val chatWithOwnerInApp: String
    val fundiBadgeTitle: String
    val shopBadgeTitle: String
    val contactInformationTitle: String
    val deliveryAvailableShort: String
    val storePickupShort: String

    // Shops & Craftsmen
    val shopsHeadingTitle: String
    val mafundiHeadingTitle: String
    val noShopsFoundTitle: String
    val noShopsFoundSubtitle: String
    val noFundisFoundMarketTitle: String
    val noFundisFoundMarketSubtitle: String
    val completedWorkPortfolioTitle: String
    val completedWorkPortfolioSubtitle: String
    val tradeFilterAll: String
    val tradeFilterCarpenter: String
    val tradeFilterElectrician: String
    val tradeFilterPlumber: String
    val tradeFilterPainter: String
    val tradeFilterDecor: String

    // AI Room Visualizer
    val aiVisualizerTitle: String
    val aiVisualizerSubtitle: String
    val uploadRoomPhotoCta: String
    val aiTemplatesTitle: String
    val aiTemplatesSubtitle: String
    val aiBeforeLabel: String
    val aiAfterLabel: String
    val aiUseTemplateBtn: String
    val aiTemplateSingleRoom: String
    val aiTemplateSelfContained: String
    val aiTemplateLivingRoom: String
    val aiTemplateSingleRoomItems: String
    val aiTemplateSelfContainedItems: String
    val aiTemplateLivingRoomItems: String

    // Market Map Labels
    val marketMapLegendShopsItems: String
    val marketMapLegendSponsored: String
    val marketMapLegendVerified: String
    val marketMapSatelliteLabel: String
    val marketMapViewLabel: String
    val marketMapOpenBtn: String
    val marketMapInquireLabel: String
    val marketMapSearchPlaceholder: String
    val marketMapKindShop: String
    val marketMapKindItem: String
    val marketMapKindFundi: String

    // Supply Onboarding Modal & Listings Management
    val onboardingModalTitle: String
    val onboardingModalSubtitle: String
    val onboardingMovingOutTitle: String
    val onboardingMovingOutSubtitle: String
    val onboardingShopTitle: String
    val onboardingShopSubtitle: String
    val onboardingFundiTitle: String
    val onboardingFundiSubtitle: String
    val myListingsEmptyTitle: String
    val postFirstListingBtn: String
    val myListingsHeading: String
    val boostListingTitle: String
    val boostListingSubtitle: String
    val boostConfirmBtn: String
    val boostPaymentRefLabel: String
    val editListingTitle: String
    val deleteListingTitle: String
    fun deleteListingConfirm(title: String): String
    val saveLabel: String
    val sellerOnboardingTitle: String
    val sellerOnboardingNameLabel: String
    val sellerOnboardingPhoneLabel: String
    val sellerOnboardingWhatsappLabel: String
    val sellerOnboardingAreaLabel: String
    val saveAndContinueLabel: String
    val closeLabel: String

    // Cross-linking & Local Transport
    val unfurnishedCalloutTitle: String
    fun unfurnishedCalloutSubtitle(mtaa: String): String
    val recommendedTransportTitle: String
    val transportHintBajaji: String
    val transportHintGuta: String
    val transportHintKirikuu: String

    // Post Furniture / Post Shop / Furniture Choice
    val postFurnitureTitle: String
    val postFurnitureSubtitle: String
    val postFurnitureMovingOutTitle: String
    val postFurnitureSubmitBtn: String
    val postFurnitureSubmittingBtn: String
    val postFurnitureMtaaLabel: String
    val postFurnitureLeadTimeHint: String
    val postFurnitureMaterialHint: String
    val postFurnitureWhatsappLabel: String
    val postFurnitureSupplySectionTitle: String
    val postFurniturePricingSectionTitle: String
    val postFurnitureDeliverySectionTitle: String
    val postFurniturePaymentSectionTitle: String
    val postShopTitle: String
    val postShopSubmitBtn: String
    val postShopSubmittingBtn: String
    val postShopPortfolioLabel: String
    val postShopAddPortfolioBtn: String
    val furnitureChoiceTopTitle: String
    val furnitureChoiceHeading: String
    val furnitureChoiceSubheading: String
    val furnitureChoiceBrowseTitle: String
    val furnitureChoiceBrowseSubtitle: String
    val furnitureChoicePostTitle: String
    val furnitureChoicePostSubtitle: String

    // Rooms-to-Furniture Cross-Link
    val furnishRoomCalloutTitle: String
    fun furnishRoomCalloutSubtitle(mtaa: String): String
    val furnishRoomCalloutCta: String

    // WhatsApp pre-filled message builders
    fun formatWhatsAppProductInquiry(
        ownerName: String,
        title: String,
        price: String,
        area: String,
        reference: String
    ): String

    fun formatWhatsAppShopInquiry(
        name: String,
        area: String,
        isFundi: Boolean,
        reference: String
    ): String

    // Seller Portal Strings
    val sellerOverview: String
    val sellerOrders: String
    val sellerMyProducts: String
    val sellerMyShop: String
    val sellerPortalTitle: String

    val setUpShop: String
    val shareShopWhatsApp: String
    val pendingVerification: String
    val verifiedShopBadge: String
    val onboardingTitle: String
    val onboardingStep1: String
    val onboardingStep2: String
    val onboardingStep3: String

    val totalSales: String
    val activeOrders: String
    val customerReach: String
    val customerReachSub: String
    val postFirstProductCta: String

    val sameAsPhone: String
    val emailOptional: String
    val deliveryTermsLabel: String
    val deliveryOptionFreeDar: String
    val deliveryOptionBuyerPays: String
    val deliveryOptionUpcountry: String
    val openingHoursLabel: String
    val openingHoursPlaceholder: String
    val payoutSectionTitle: String
    val payoutPhoneLabel: String
    val payoutNameLabel: String
    val tinNumberLabel: String
    val shopPhotosLabel: String

    val noProductsListedYet: String
    val noProductsListedSubtitle: String
    val postProductCta: String
    val filterAll: String
    val filterAvailable: String
    val filterSold: String
    val filterBoosted: String

    val totalEarned: String
    val pendingPayout: String
    val ordersAll: String
    val ordersPending: String
    val ordersPreparing: String
    val ordersCompleted: String
    val paidBadge: String
    val pendingPaymentBadge: String
    val whatsAppBuyer: String
    val callBuyer: String
    val startPreparing: String
    val outForDelivery: String
    val markDelivered: String
    val deliveredBadge: String
    val noOrdersYetTitle: String
    val noOrdersYetSubtitle: String
}

object EnStrings : RoomifyStrings {
    override val appName = "ROOMIFY"
    override val explore = "Explore"
    override val dashboard = "Dashboard"
    override val savedRooms = "Favourites"
    override val myBookings = "My Bookings"
    override val messages = "Messages"
    override val ownerDashboard = "Owner Dashboard"
    override val postARoom = "Post a Room"
    override val adminPanel = "Admin Panel"
    override val account = "ACCOUNT"
    override val search = "SEARCH"
    override val filters = "Filters"
    override val profile = "My Profile"
    override val logout = "Logout"
    override val loginRegister = "Login / Register"
    override val searchPlaceholder = "Search by area, property name or location"
    override val monthlyRent = "Monthly Rent"
    override val beds = "Beds"
    override val baths = "Baths"
    override val area = "Area"
    override val available = "Available"
    override val pending = "Pending"
    override val rented = "Rented"
    override val propertyDetails = "Property Details"
    override val contactOwner = "Contact Owner"
    override val success = "Success"
    override val failure = "Failure"
    override val language = "Language"
    override val selectLanguage = "Select Language"
    override val tagline = "Smart Room Solutions"
    override val loading = "Loading..."
    override val listYourProperty = "List Your Property"
    override val fillDetailsToGetStarted = "Fill in the details below to get started"
    override val ownerInformation = "Owner Information"
    override val propertyLocation = "Property Location"
    override val basicInformation = "Basic Information"
    override val amenities = "Amenities"
    override val rulesAndContact = "Rules & Contact"
    override val media = "Media"
    override val addPhotos = "Add Photos"
    override val video = "Video"
    override val contract = "Contract"
    override val postProperty = "Post Property"
    override val ownerFullName = "Owner full name"
    override val mapLocation = "Map Location"
    override val enterManually = "Enter Manually"
    override val streetAddress = "Street address"
    override val latitude = "Latitude"
    override val longitude = "Longitude"
    override val useCurrentLocation = "Use My Current Location"
    override val searchAndShowOnMap = "Search & Show on Map"
    override val propertyTitle = "Property title"
    override val description = "Description"
    override val price = "Price"
    override val propertyType = "Property Type"
    override val rooms = "Rooms"
    override val bathrooms = "Baths"
    override val houseRulesOptional = "House rules (optional)"
    override val phoneNumber = "Phone number"
    override val emailAddressOptional = "Email address (optional)"
    override val postingYourProperty = "Posting your property…"
    override val mySearches = "My Searches"
    override val imageUnavailable = "Image unavailable"
    override val noPropertyImages = "No property images available"
    override val noMatchingProperties = "No matching properties found."
    override fun noMatchingPropertiesIn(area: String) = "No matching properties found in $area."
    override val invalidCoordinatesWarning = "Matching properties found, but with invalid location coordinates."

    // Auth & Onboarding
    override val welcomeBack = "Welcome Back"
    override val signInToAccount = "Sign in to your account"
    override val emailAddress = "Email Address"
    override val email = "Email"
    override val password = "Password"
    override val confirmPassword = "Confirm Password"
    override val forgotPassword = "Forgot Password?"
    override val forgot = "Forgot?"
    override val login = "LOG IN"
    override val signIn = "Sign In"
    override val or = "OR"
    override val continueWithGoogle = "Continue with Google"
    override val guest = "Guest"
    override val signUp = "Sign Up"
    override val back = "Back"
    override val findYourNextHome = "Find your next home"
    override val enterDetailsToContinue = "Enter your details to continue."
    override val createAccount = "Create Account"
    override val joinRoomify = "Join Roomify today"
    override val fullName = "Full Name"
    override val confirmYourPassword = "Confirm your password"
    override val registering = "Registering..."
    override val alreadyHaveAccount = "Already have an account?"
    override val selectYourRole = "Select Your Role"
    override val iAmTenant = "I am looking for a room"
    override val iAmOwner = "I am a property owner"
    override val iAmDalali = "I am a real estate agent (Dalali)"
    override val tenantRole = "Tenant"
    override val ownerRole = "Owner"
    override val dalaliRole = "Dalali"
    override val welcomeToRoomify = "Welcome to Roomify"
    override val chooseHowToContinue = "Choose how you want to continue"
    override val propertyOwner = "Property Owner"
    override val dalaliAgent = "Dalali / Agent"
    override val authorizeSupportiveAgent = "Authorize Supportive Agent"
    override val addSupportiveAgentDetails = "Authorize Agent"
    override val agentNamePrompt = "Agent Full Name"
    override val agentPhonePrompt = "Phone Number"
    override val agentPasswordPrompt = "Password / PIN"
    override val operatingAreaPrompt = "Operating Area / Mtaa"
    override val assignToProperties = "Assign to my listed properties"
    override val authorizedAgents = "Authorized Agents"
    override val suspendAccess = "Suspend Access"
    override val restoreAccess = "Restore Access"
    override val revokeAccess = "Revoke Access"
    override val permissions = "Permissions"
    override val manageViewingRequests = "Manage Viewing Requests"
    override val coordinateBookings = "Coordinate Booking Requests"

    // Sidebar & Preferences & Navigation
    override val myDashboard = "My Dashboard"
    override val overview = "Overview"
    override val favourites = "Favourites"
    override val management = "Management"
    override val dalaliTools = "Dalali Tools"
    override val administration = "Administration"
    override val nearbyMe = "Near me"
    override val preferences = "Preferences"
    override val location = "Location"
    override val whatAreYouLookingFor = "What are you looking for?"
    override val maxBudget = "Max budget"
    override val status = "Status"
    override val singleRoom = "Single Room"
    override val selfContained = "Self-Contained"
    override val apartment = "Apartment"
    override val house = "House"
    override val officeFrame = "Office / Frame"
    override val applyFilter = "Apply Filter"
    override val clearFilter = "Clear Filter"
    override val clearFilters = "Clear Filters"
    override val noPropertiesFound = "No properties found"
    override val tryChangingFilters = "Try changing your location, property type, or budget filters."
    override val furnitureHub = "Furniture Hub"
    override val furnishYourSpace = "Furnish Your Space"
    override val accountSettings = "Account Settings"
    override val yourLivingSpacePartner = "Your living space partner"

    // Market Map Strings
    override val marketMapTitle = "Shops & Products Map"
    override val marketMapSubtitle = "Shops, Craftsmen & Home Goods in Tanzania"
    override val marketMapFilters = "Market Map Filters"
    override val listingType = "Listing Type"
    override val products = "Products"
    override val shops = "Shops"
    override val craftsmenAndServices = "Craftsmen & Services"
    override val categoryProductService = "Product & Service Category"
    override val areaLocation = "Area / Neighborhood"
    override val minBudget: String get() = "Min Budget (${org.com.util.CurrencyManager.selectedCurrency.name})"
    override val verifiedSellersOnly = "Verified Sellers Only"
    override val sponsoredOnly = "Sponsored Listings Only"
    override val applyMarketFilters = "Apply Market Filters"
    override val noMarketResults = "No Shops or Products Found"
    override val tryChangingMarketFilters = "Try changing your area, category, or budget filters."
    override val upfrontRentLabel = "Upfront Rent"

    // Profile & Settings
    override val accountDetails = "Account Details"
    override val editProfileInfo = "Edit Profile Info"
    override val namePhoneBio = "Name, Phone, Bio"
    override val securitySettings = "Security & Settings"
    override val changePassword = "Change Password"
    override val helpSupport = "Help & Support"
    override val editProfile = "Edit Profile"
    override val saveChanges = "Save Changes"
    override val cancel = "Cancel"
    override val bio = "Bio"
    override val role = "Role"

    // Property & Booking & Chat
    override val bookNow = "Book Now"
    override val amenitiesAndFeatures = "Amenities & Features"
    override val houseRules = "House Rules"
    override val reviews = "Reviews"
    override val ratings = "Ratings"
    override val writeAReview = "Write a Review"
    override val share = "Share"
    override val save = "Save"
    override val unsave = "Unsave"
    override val bookingDetails = "Booking Details"
    override val moveInDate = "Move-in Date"
    override val duration = "Duration"
    override val months = "Months"
    override val totalAmount = "Total Amount"
    override val confirmBooking = "Confirm Booking"
    override val typeMessage = "Type a message..."
    override val send = "Send"

    // Furniture & Shops & AI Planner
    override val furnitureCatalog = "Furniture Catalog"
    override val postFurniture = "Post Furniture"
    override val postShop = "Post Shop"
    override val spacePlanner = "Space Planner"
    override val aiRoomArranger = "AI Room Visualizer"
    override val arrangeRoom = "Arrange Room"
    override val dimensions = "Dimensions"
    override val itemTitle = "Item Title"
    override val category = "Category"

    override val catAll = "All"
    override val catFurniture = "Furniture"
    override val catDecor = "Home Decor"
    override val catPlants = "Flowers & Plants"
    override val catLighting = "Lighting"
    override val catHomeAppliances = "Home Appliances"
    override val catBedsMattresses = "Beds & Mattresses"
    override val catSofasSeating = "Sofas & Seating"
    override val catTablesDesks = "Tables & Desks"
    override val catWardrobesStorage = "Wardrobes & Storage"
    override val catWardrobesTablesDesks = "Wardrobes, Tables & Desks"
    override val catCurtainsCarpets = "Curtains & Carpets"
    override val catKitchenware = "Kitchenware"
    override val catBathroomSanitary = "Bathroom & Sanitary"
    override val catElectronicsAppliances = "Electronics & Appliances"
    override val catOfficeWorkspace = "Office & Workspace"
    override val catOfficeFrameSetup = "Office & Frame Setup"
    override val catCraftsmenServices = "Craftsmen & Services"

    // Dashboard & Analytics & Actions
    override val totalRevenue = "Total Revenue"
    override val activeListings = "Active Listings"
    override val totalTenants = "Total Tenants"
    override val totalBookings = "Total Bookings"
    override val recentActivity = "Recent Activity"
    override val viewAll = "View All"
    override val action = "Action"
    override val approve = "Approve"
    override val reject = "Reject"
    override val delete = "Delete"
    override val edit = "Edit"
    override val all = "All"

    override val selectPropertyLocation = "Select Property Location"
    override val myCurrentLocation = "My Current Location"
    override val confirmLocation = "CONFIRM LOCATION"
    override val noLocationSelected = "No location selected"
    override val resolvingLocation = "Resolving location..."
    override val locationResolved = "Location Set"
    override val couldNotResolvePlaceName = "Place name could not be resolved. Please complete Region/District/Mtaa manually."
    override val gpsUnavailable = "GPS location unavailable. Please select manually."
    override val distanceToMainRoad = "Distance to Main Road"
    override val roadside = "Roadside"
    override val sharedFacilities = "Shared Facilities & Amenities"
    override val roomConditionTags = "Room Condition & Setup"
    override val tiledFloor = "Tiled Floor"
    override val ceilingFan = "Ceiling Fan"
    override val goodVentilation = "Good Ventilation"
    override val basicUnfurnished = "Unfurnished / Basic"
    override val totalUpfrontRent = "Total Upfront Rent"
    override val monthlyRentLabel = "Monthly Rent"
    override val photosUploadedLabel = "Photos Uploaded"
    override val videoUploadedLabel = "Video Uploaded"
    override val contractUploadedLabel = "Lease Contract Uploaded"
    override val replaceLabel = "Replace"
    override val removeLabel = "Remove"
    override val viewLabel = "View"
    override val summaryOfListing = "PROPERTY SUMMARY"
    override val verifiedConfirmed = "Confirmed"
    override val notConfirmed = "Not Confirmed"

    // Fundi Service Requests
    override val findFundiTitle = "Find a Verified Fundi"
    override val findFundiSubtitle = "Pick a service category to browse nearby Fundis ranked by distance, rating & verification"
    override val myServiceRequests = "My Service Requests"
    override val myServiceRequestsSubtitle = "Track quotes, ongoing Fundi jobs & completed ratings"
    override val incomingServiceRequests = "Service Requests"
    override val requestService = "Request Service"
    override val quickRequestTitle = "Quick Request (3 Nearest Verified Fundis)"
    override val quickRequestDesc = "Send this job to the 3 nearest verified Fundis — first to accept gets the job."
    override val sendQuickRequest = "Send Quick Request"
    override val serviceCategoryPlumber = "Plumber"
    override val serviceCategoryElectrician = "Electrician"
    override val serviceCategoryCarpenter = "Carpenter"
    override val serviceCategoryPainter = "Painter"
    override val serviceCategoryDecor = "Decor"
    override val verifiedFundisOnly = "Verified Only"
    override val jobDescriptionLabel = "Job Description"
    override val jobAddressLabel = "Job Address"
    override val preferredDateLabel = "Preferred Date (e.g. 2026-12-28)"
    override val optionalBudgetLabel: String get() = "Estimated Budget (${org.com.util.CurrencyManager.selectedCurrency.name}, optional)"
    override val attachJobPhotos = "Attach Photos (optional)"
    override val submitServiceRequest = "Send Request"
    override val noFundisFoundTitle = "No Fundis Found"
    override val noFundisFoundSubtitle = "Try another service category or turn off Verified Only."
    override val noRequestsFoundTitle = "No service requests yet"
    override val noRequestsFoundSubtitle = "When clients request your services, their job inquiries will appear here."
    override val acceptRequest = "Accept"
    override val declineRequest = "Decline"
    override val counterOfferLabel = "Counter-offer"
    override val startJobLabel = "Start Job"
    override val completeJobLabel = "Mark Completed"
    override val cancelRequestLabel = "Cancel Request"
    override val confirmCompletionLabel = "Confirm Completion"
    override val rateFundiLabel = "Rate Fundi"
    override val agreedPriceLabel = "Agreed Price"
    override val quotedPriceLabel = "Quoted Price"
    override val rateCardsLabel = "Rate Card"
    override val chatWithFundi = "Chat"
    override val statusRequested = "Requested"
    override val statusAccepted = "Accepted"
    override val statusInProgress = "In Progress"
    override val statusCompleted = "Completed"
    override val statusDeclined = "Declined"
    override val statusCancelled = "Cancelled"
    override val dismissLabel = "Dismiss"

    // Property Posting Wizard (Phase 7)
    override val postChooseTypeTitle = "What are you posting?"
    override val postChooseTypeSubtitle = "Choose one option to start a tailored flow"
    override val postOneRoomTitle = "One room"
    override val postOneRoomExample = "e.g. Single room, self-contained, apartment, house, or shop frame"
    override val postBuildingTitle = "Building"
    override val postBuildingExample = "e.g. Apartment block or rental house with multiple rooms or floors"
    override val postStepBasics = "Basics"
    override val postStepBasicsSubtitle = "Category, rent, advance, area & phone"
    override val postStepPhotos = "Photos"
    override val postStepPhotosSubtitle = "Add at least 3 photos (first is cover)"
    override val postStepReviewPublish = "Review & Publish"
    override val postStepReviewSubtitle = "Preview your listing and publish"
    override val moreDetailsOptional = "More details (optional)"
    override val moreDetailsHint = "LUKU, curfew, parking, title, viewing fee & amenities"
    override val contactPhoneRequiredLabel = "Contact Phone *"
    override val contactPhonePlaceholder = "e.g. 0712345678"
    override val minPhotosRequirement = "Add at least 3 photos. The first photo is used as the cover."
    override val coverPhotoBadge = "Cover"
    override val setAsCoverLabel = "Set cover"
    override val addMorePhotosLabel = "Add Photos"
    override val optionalExtrasLabel = "Optional Video & Lease Contract"
    override val livePreviewTitle = "Live Listing Preview"
    override val publishSummaryTitle = "Publish Summary"
    override val photosCountLabel = "Photos"
    override val errCategoryRequired = "Please select a property category."
    override val errRentRequired = "Enter a valid monthly rent greater than 0."
    override val errAdvanceRequired = "Select a valid advance duration."
    override val errRegionRequired = "Please select a region."
    override val errDistrictRequired = "Please select a district."
    override val errMtaaRequired = "Please enter the street or neighborhood."
    override val errMapLocationRequired = "Please pin the location on the map."
    override val pinLocationOnMapLabel = "Pin Location on Map"
    override val changeMapPinLabel = "Change Pin"
    override val locationPinnedBadge = "Pinned on Map"
    override val tapToPinOnMapSubtitle = "Tap to pick exact coordinates on Google Maps"
    override val errPhoneRequired = "Enter a valid contact phone number (at least 9 digits)."
    override val errViewingFeeRequired = "Enter a viewing fee greater than 0."
    override val errMinPhotosRequired = "Please add at least 3 photos before continuing."
    override val errOwnerAuthRequired = "Please confirm you are authorized to post this property."

    // Building Flow (Phase 7 Step 2)
    override val postBuildingStep1Title = "Building Info & Floors"
    override val postBuildingStep1Subtitle = "Name, floors, area, advance & contact phone"
    override val postBuildingStep2Title = "Floors & Unit Table"
    override val postBuildingStep2Subtitle = "Add room types, rents per floor & bulk edit units"
    override val postBuildingStep3Title = "Details per Room Type"
    override val postBuildingStep3Subtitle = "Configure each room type once — applied only to matching units"
    override val postBuildingStep4Title = "Photos & Publish"
    override val postBuildingStep4Subtitle = "Building photos, preview & publish summary"
    override val buildingNameLabel = "Building / Complex Name *"
    override val buildingNamePlaceholder = "e.g. Mikocheni Plaza Apartments"
    override val numberOfFloorsLabel = "Number of Floors *"
    override val floorLabel = "Floor"
    override val allFloorsLabel = "All Floors"
    override val unitPrefixLabel = "Unit Prefix"
    override val unitPrefixPlaceholder = "e.g. A- (optional)"
    override val copyFloor1ToAllLabel = "Copy Floor 1 to all floors"
    override val addRoomTypeLabel = "Add Room Type"
    override val roomCountLabel = "Units"
    override val unitTableTitle = "Unit Table & Bulk Edit"
    override val unitTableSubtitle = "Hover or tap any unit row to inspect badges, edit, or select for bulk actions"
    override val bulkEditLabel = "Bulk Edit"
    override val applyToSelectedLabel = "Apply to Selected"
    override val selectAllLabel = "Select All"
    override val clearSelectionLabel = "Clear"
    override val detailsPerTypeTitle = "Room Type Details"
    override val detailsPerTypeSubtitle = "Set details once per room type used in your building"
    override val floorsCountLabel = "Floors"
    override val unitsCountLabel = "Units"
    override val errBuildingNameRequired = "Please enter the building name."
    override val errFloorsRequired = "Building must have at least 1 floor."
    override val errBuildingUnitsRequired = "Add at least one room type with 1 or more units."
    override val errFloorRentRequired = "Enter a valid monthly rent greater than 0 for every room type."

    // Media Attachment & Draft Retry (Phase 7 Step 3)
    override val draftSavedRetryTitle = "Saved safely as Draft — upload incomplete"
    override val draftSavedRetrySubtitle = "Your listing is saved as a draft so you will not lose any work. Tap below to retry only the failed uploads and publish."
    override val retryUploadPublishLabel = "Retry Upload & Publish"
    override val uploadProgressTitle = "Uploading media & publishing"
    override val uploadStatePending = "Pending"
    override val uploadStateUploading = "Uploading"
    override val uploadStateDone = "Done"
    override val uploadStateFailed = "Failed"
    override val extraUnitPhotosLabel = "Extra photos"
    override val buildingSharedPhotosNote = "Building photos and video appear on every unit automatically. You can optionally add extra photos per unit in Step 2."

    // Property Posting Wizard Full Strings & Validation (Phase 7 Step 4)
    override val wizardContinue = "Continue"
    override val wizardSaveDraft = "Save Draft"
    override val wizardDraftShort = "Draft"
    override val wizardPublishListing = "Publish Listing"
    override val wizardPublishShort = "Publish"
    override val wizardRetryShort = "Retry"
    override val wizardSubmitting = "Submitting..."
    override val wizardSavingShort = "Saving..."
    override val wizardUploadingMedia = "Uploading media..."
    override val wizardGoToDashboard = "Go to Dashboard"
    override val wizardSuccessTitle = "Listing Published!"
    override val wizardSuccessDefaultMessage = "Your property has been saved successfully on ROOMIFY."
    override val wizardDeleteLabel = "Delete"
    override val step1CategoryTitle = "1. Property Category"
    override val step1CategorySubtitle = "Choose the type that best describes your room"
    override val step2RentAdvanceTitle = "2. Rent & Advance"
    override val step2RentAdvanceSubtitle = "Enter monthly rent and advance months"
    override val monthlyRentRequiredLabel: String get() = "Monthly Rent (${org.com.util.CurrencyManager.selectedCurrency.name}) *"
    override val advanceDurationLabel = "Advance Duration (Months):"
    override val rentAdvancePeriodLabel = "Rent Advance Period"
    override val advance1Month = "1 Month"
    override val advance3Months = "3 Months"
    override val advance6Months = "6 Months"
    override val advance12Months = "12 Months"
    override val advanceCustom = "Custom"
    override val customAdvanceMonthsLabel = "Custom Advance Months"
    override val step3LocationPhoneTitle = "3. Map Location & Contact Phone"
    override val contactPhoneHelper = "Phone number tenants will use to call or message you"
    override val listingTitleOptionalLabel = "Listing Title (Optional)"
    override val shortDescriptionOptionalLabel = "Short Description (Optional)"
    override val buildingDescriptionOptionalLabel = "Building Description (Optional)"
    override val distanceFromRoadLabel = "Distance from Main Road (meters)"
    override val viewingFeeLabel = "Viewing Fee:"
    override val viewingFeeFree = "Free"
    override val viewingFeePaid = "Paid"
    override val viewingFeeFreeDirect = "Free (Direct by Owner)"
    override val viewingFeeAmountLabel: String get() = "Viewing Fee (${org.com.util.CurrencyManager.selectedCurrency.name})"
    override val viewingFeeQuestionTitle = "Is there a viewing fee?"
    override val viewingFeeQuestionSubtitle = "Facilitation or viewing fee"
    override val buildingOptionalDetailsSubtitle = "Building description, road distance, and viewing fee"
    override val optionalMediaSubtitle = "Short walkthrough video or sample lease contract (optional)"
    override val addVideoButton = "+ Add Video"
    override val addLeaseContractButton = "+ Add Lease Contract"
    override val livePreviewSingleSubtitle = "How tenants will see your listing"
    override val livePreviewBuildingSubtitle = "How your building and units will appear"
    override val newBuildingPlaceholder = "New Building"
    override val ownerAuthorizationCheckbox = "I confirm that I am the owner or authorized representative."
    override val buildingComplexLabel = "Building / Complex"
    override val singleRoomListingLabel = "Single Listing"
    override val summaryPropertyType = "Property Type:"
    override val summaryLocation = "Location:"
    override val summaryRoadDistance = "Road Distance:"
    override val summaryAdvanceDuration = "Advance Duration:"
    override val summaryViewingFee = "Viewing Fee:"
    override val summaryOwnerAuth = "Owner Authorization:"
    override val summaryAuthorized = "Confirmed"
    override val summaryNotConfirmed = "Not Confirmed"
    override val editUnitTitlePrefix = "Edit Unit"
    override val unitLabelField = "Unit Label / Room No."
    override val monthlyRentTzsLabel: String get() = "Monthly Rent (${org.com.util.CurrencyManager.selectedCurrency.name})"
    override val advanceMonthsField = "Advance Months"
    override val availabilityStatusLabel = "Availability Status:"
    override val saveUnitChangesLabel = "Save Unit Changes"
    override val searchUnitPlaceholder = "Search unit number or category (e.g. 101, A-202)..."
    override val newRentTzsLabel: String get() = "New Rent (${org.com.util.CurrencyManager.selectedCurrency.name})"
    override val changeTypeLabel = "Change Type"
    override val noMatchingUnitsMessage = "No units match the current filter."
    override val sharedAmenitiesOptionalLabel = "Shared Building Amenities (Optional)"
    override val selectOptionalRoomFeaturesHint = "Select optional room condition tags"
    override val constraintSharedToiletTitle = "Shared Toilet Ratio"
    override val constraintSharedToiletSubtitle = "Ratio of rooms sharing one toilet"
    override val constraintElectricityTitle = "Electricity (LUKU)"
    override val constraintElectricitySubtitle = "Shared meter or sub-meter"
    override val constraintGateCurfewTitle = "Gate Curfew"
    override val constraintGateCurfewSubtitle = "Gate closing policy"
    override val constraintWaterSourceTitle = "Water Source"
    override val constraintWaterSourceSubtitle = "Primary water supply"
    override val constraintLandlordResidentTitle = "Landlord Lives on Premises?"
    override val constraintLandlordResidentSubtitle = "Does the owner live in this compound?"
    override val constraintIndependentLukuTitle = "Independent LUKU Meter"
    override val constraintIndependentLukuSubtitle = "Dedicated electricity meter per unit"
    override val constraintTilesGypsumTitle = "Tiles & Gypsum Ceiling"
    override val constraintTilesGypsumSubtitle = "Tiled floor with gypsum ceiling finish"
    override val constraintWardrobeTitle = "Built-in Wardrobe"
    override val constraintWardrobeSubtitle = "Wall-mounted closet included"
    override val constraintWaterBackupTitle = "Water Backup (Tank / Borehole)"
    override val constraintWaterBackupSubtitle = "Backup water storage available"
    override val constraintFencedTitle = "Fenced Compound"
    override val constraintFencedSubtitle = "Secured perimeter wall or fence with gate"
    override val constraintParkingTitle = "Car Parking Available"
    override val constraintParkingSubtitle = "Safe on-site vehicle parking"
    override val constraintSeparateKitchenTitle = "Separate Kitchen"
    override val constraintSeparateKitchenSubtitle = "Dedicated indoor kitchen area"
    override val constraintToiletsCountTitle = "Toilets / Bathrooms"
    override val constraintToiletsCountSubtitle = "Number of toilets per unit"
    override val constraintBedroomsTitle = "Bedrooms"
    override val constraintBedroomsSubtitle = "Total number of bedrooms"
    override val constraintBathroomsTitle = "Bathrooms"
    override val constraintBathroomsSubtitle = "Total number of bathrooms"
    override val constraintMasterBedroomsTitle = "Master Bedrooms"
    override val constraintMasterBedroomsSubtitle = "En-suite bedrooms with private bath"
    override val constraintFurnishingTitle = "Furnishing Status"
    override val constraintFurnishingSubtitle = "Select furniture condition"
    override val constraintGeneratorTitle = "Standby Generator"
    override val constraintGeneratorSubtitle = "Backup power available"
    override val constraintAcTitle = "Air Conditioning (AC)"
    override val constraintAcSubtitle = "AC installed inside"
    override val constraintStandaloneTitle = "Standalone Compound"
    override val constraintStandaloneSubtitle = "Private compound with no shared tenants"
    override val constraintServantQuarterTitle = "Servant Quarter (SQ)"
    override val constraintServantQuarterSubtitle = "Separate staff quarters available"
    override val constraintParkingCapacityTitle = "Parking Capacity"
    override val constraintParkingCapacitySubtitle = "Number of cars that fit in the compound"
    override val constraintSpaceTypeTitle = "Commercial Space Type"
    override val constraintSpaceTypeSubtitle = "Shop frame, office, or godown"
    override val constraintElectricityPhaseTitle = "Electricity Phase"
    override val constraintElectricityPhaseSubtitle = "Single Phase for standard use, Three Phase for machinery"
    override val constraintMainRoadTitle = "Faces Main Road"
    override val constraintMainRoadSubtitle = "Direct visibility on the main road"
    override val constraintPrivateToiletTitle = "Private Internal Toilet"
    override val constraintPrivateToiletSubtitle = "Dedicated restroom inside the office/shop"
    override val constraintTaxesIncludedTitle = "Price Includes Taxes"
    override val constraintTaxesIncludedSubtitle = "VAT or withholding tax included in rent"
    override val errFloorCountRequired = "Room count must be at least 1."
    override val errCompleteStep1 = "Please complete all required fields in Step 1."
    override val errCompleteBuildingStep1 = "Please complete the building basics and map location in Step 1."
    override val errCompleteBuildingStep2 = "Please enter valid counts and monthly rent for every floor room type in Step 2."
    override val errCompleteBuildingStep4 = "Please add at least 3 building photos and confirm owner authorization."
    override val errSignInToPublish = "You must be signed in to publish a listing."
    override val errDeletePropertyFailed = "Failed to delete property."
    override val errSaveDraftFailed = "Failed to save draft."
    override val errUnexpectedPublish = "An unexpected error occurred while publishing."
    override val statusSavingDraft = "Saving draft..."
    override val statusPublishingListing = "Publishing listing..."
    override val statusPublishingBuilding = "Publishing building..."
    override fun monthsCountText(months: Int) = if (months == 1) "1 Month" else "$months Months"
    override fun advanceMonthsBadge(months: Int) = "$months mo advance"
    override fun appliesOnlyToCategory(category: String) = "Applies only to $category units"
    override fun statusUploadingPhotos(count: Int, isBuilding: Boolean) =
        if (isBuilding) "Uploading building photos ($count)..." else "Uploading photos ($count)..."
    override fun statusUploadingVideo(percent: Int, isBuilding: Boolean) =
        if (isBuilding) "Uploading building video... $percent%" else "Uploading video... $percent%"
    override fun statusUploadingContract() = "Uploading lease contract..."
    override val yesLabel = "Yes"
    override val noLabel = "No"
    override val roomSittingRoomLabel = "Room & Sitting Room"
    override val notSetLabel = "Not set"
    override val perMonthShort = "/ mo"
    override val reservedLabel = "Reserved"
    override val quickAmenitiesList = listOf("DAWASA Water (24/7)", "Water Tank", "Fenced Compound", "24/7 Security", "Parking", "WiFi")
    override val furnishingOptionsList = listOf("Unfurnished", "Semi-Furnished", "Fully Furnished")
    override fun buildingUnitsSummary(count: Int) = "Building / Complex ($count Units)"
    override fun statusUploadingUnitPhotos(unitLabel: String) = "Uploading extra photos for unit $unitLabel..."

    // Roomify Market Sidebar & Unified Navigation
    override val marketTitle = "Roomify Market"
    override val marketSidebarSubtitle = "Furnish Your Space"
    override val marketNavOverview = "Overview"
    override val marketNavProducts = "Products"
    override val marketNavShopsMafundi = "Shops & Craftsmen"
    override val marketNavMap = "Shops Map"
    override val marketNavAiVisualizer = "AI Room Visualizer"
    override val marketNavMyListings = "My Listings"
    override val marketNavSellerWorkspace = "Seller Dashboard"
    override val marketNavFundiWorkspace = "Fundi Workspace"
    override val marketRoomsHubLabel = "ROOMS HUB"
    override val backToRoomsTitle = "Back to Rooms"
    override val backToRoomsSubtitle = "Find Your Living Space"
    override val backToDashboard = "Back to Dashboard"
    override val marketSidebarEyebrow = "ROOMIFY MARKET"
    override val backToOverview = "Back to Overview"
    override val sellOrRegisterFundiCta = "Sell Item / Register as Fundi"
    override val customerPanel = "Customer Panel"
    override val dalaliDashboard = "Dalali Dashboard"
    override val marketLocationPlaceholder = "Mwenge, Sinza, Kariakoo, UDSM..."
    override val marketTrustAndDelivery = "Trust & Delivery"
    override val marketChipReadyMade = "Ready-Made"
    override val marketChipCustomFundi = "Custom by Fundi"
    override val marketChipUsedMovingOut = "Used / Moving-Out"
    override val marketChipShops = "Shops"
    override val marketChipMafundi = "Craftsmen"
    override val marketChipVerifiedShop = "Verified Shop / Fundi"
    override val marketChipFreeDelivery = "Free Delivery"
    override val marketChipPayOnDelivery = "Pay on Delivery"
    override val marketChipInstallments = "Installments"
    override val marketNearbySubtitle = "Discover nearby shops & furniture"
    override val marketBudgetShortPlaceholder: String get() = if (org.com.util.CurrencyManager.selectedCurrency == org.com.util.Currency.USD) "Max USD (e.g. 100)" else "Max TZS (e.g. 300k)"
    override val marketResultsSuffix = "results"
    override val marketAvailableSuffix = "Available"
    override val marketConnectionIssue = "Connection Issue"
    override val marketSellShortCta = "+ Sell"
    override val marketRefreshCta = "Refresh"
    override val marketPostItemShortCta = "+ Post Item"
    override val marketEmptyOverviewSubtitle = "Unable to find recent listings right now. Refresh to reload or post an item for sale."
    override val marketKitViewItemsCta = "View Items"
    override val marketKitBuyCta = "Buy Kit"
    override val marketQuickMap = "Market Map"
    override val marketQuickShops = "Shops"
    override val marketQuickMafundi = "Craftsmen"
    override val marketQuickAiVisualizer = "AI Visualizer"
    override val marketMapBackPill = "← Market"
    override val marketMapErrorTitle = "Connection Issue"
    override val marketMapErrorSubtitle = "Unable to load market listings right now."
    override val marketMapRetryCta = "Retry"
    override val marketMapEmptyTitle = "No Listings Found"
    override val marketMapClearFilterCta = "Clear Filter"

    // Market Overview
    override val marketHeroBadge = "ROOMIFY MARKETPLACE"
    override val marketHeroTitle = "Furnish Your Space"
    override val marketHeroSubtitle = "Explore verified furniture shops, skilled craftsmen, and ready-to-move-in setups."
    override val marketHeroSearchPlaceholder = "Search beds, sofas, shops, or fundi..."
    override val marketSellerSummaryTitle = "Seller Summary"
    override val marketFeaturedTitle = "Featured & Sponsored"
    override val marketSponsoredBadge = "Sponsored"
    override val marketRecentProductsTitle = "Recent Products"
    override val marketMetricYourItems = "Your Items"
    override val marketMetricViews = "Views"
    override val marketMetricWhatsApp = "WhatsApp"
    override val marketMetricCalls = "Calls"
    override val marketMetricInquiries = "Inquiries"
    override val marketStarterPacksTitle = "Move-In Supplier Kits"
    override val marketStarterPacksSubtitle = "Curated room bundles by room type"
    override val marketPackSingleRoom = "Single Room Starter Pack"
    override val marketPackSingleRoomDesc = "4x6 bed, mattress, curtains & small table"
    override val marketPackSelfContained = "Self-Contained Setup"
    override val marketPackSelfContainedDesc = "5x6 bed, wardrobe, study desk & gas cooker"
    override val marketPackLivingRoom = "Living Room Setup"
    override val marketPackLivingRoomDesc = "Sofa set, coffee table, carpet & TV stand"
    override val marketPackEstimatedTotal = "Est. total"
    override val marketPackBrowseItems = "Browse Pack Items"

    // Products & Filters
    override val marketSearchBarPlaceholder = "Search beds, sofas, tables, shops..."
    override val clearSearch = "Clear Search"
    override val marketSearchProductsPlaceholder = "Search furniture, decor, items..."
    override val marketAllAreas = "All Areas"
    override val marketAreaLabel = "Area"
    override val marketMinPricePlaceholder: String get() = if (org.com.util.CurrencyManager.selectedCurrency == org.com.util.Currency.USD) "Min USD" else "Min TZS"
    override val marketMaxPricePlaceholder: String get() = if (org.com.util.CurrencyManager.selectedCurrency == org.com.util.Currency.USD) "Max USD" else "Max TZS"
    override val marketMaxBudgetPlaceholder: String get() = if (org.com.util.CurrencyManager.selectedCurrency == org.com.util.Currency.USD) "e.g. 100" else "e.g. 200,000"
    override val marketSupplyFilterLabel = "Supply Type"
    override val marketNoProductsTitle = "No Products Found"
    override val marketNoProductsListedYet = "No Products Listed Yet"
    override val marketNoProductsSubtitle = "Try adjusting your filters or searching with different keywords."
    override val marketClearAllFilters = "Clear All Filters"
    override val marketInStockLabel = "In Stock"
    override val marketOutOfStockLabel = "Sold Out"
    override fun marketItemsAvailableCount(count: Int) = "$count available"

    // Supply Types, Pricing Modes, Transport & Trust Badges
    override val supplyTypeReadyMade = "Ready-Made / New"
    override val supplyTypeCustomFundi = "Custom-Made by Fundi"
    override val supplyTypeUsedMovingOut = "Used / Moving-Out Sale"
    override val priceModeFixed = "Fixed"
    override val priceModeNegotiable = "Negotiable"
    override val priceModeStartingFrom = "Starting From"
    override fun formatStartingFrom(formattedAmount: String) = "From $formattedAmount"
    override val leadTimeLabel = "Lead Time"
    override val materialTypeLabel = "Material / Wood"
    override val transportAndDeliveryTitle = "Transport & Delivery"
    override val deliveryFreeBadge = "Free Delivery"
    override val deliveryBuyerCoversBadge = "Buyer Covers Transport"
    override val assemblyIncludedBadge = "Assembly Included"
    override val recommendedTransportLabel = "Recommended Transport"
    override val transportBajaji = "Bajaji"
    override val transportGuta = "Guta"
    override val transportKirikuu = "Kirikuu / Pickup"
    override val physicalShopVerifiedBadge = "Verified Shop / Fundi"
    override val workshopVerifiedShort = "Workshop Verified"
    override val payOnDeliveryBadge = "Pay on Delivery"
    override val installmentsAcceptedBadge = "Installments Accepted"
    override val approxDistanceSuffix = "km away"
    override val neighborhoodsLabel = "Neighborhood"
    override val totalPriceLabel = "Price"
    override val quantityLabel = "Quantity"
    override val viewDetailsShort = "View"
    override val markSoldLabel = "Mark Sold"
    override val markAvailableLabel = "Mark Available"
    override val chatLabel = "Chat"
    override val whatsappLabel = "WhatsApp"
    override val callNowLabel = "Call Now"
    override val openShopLabel = "Open Shop"
    override val soldByLabel = "Sold by"
    override val productDescriptionTitle = "Product Description"
    override val tryInRoomAiTitle = "Preview in Your Room"
    override fun tryInRoomAiSubtitle(title: String) = "Visualize how '$title' fits before you buy"
    override val catalogTitle = "Product Catalog"
    override val catalogEmptyTitle = "No Items in Catalog"
    override val catalogEmptySubtitle = "This seller has not added any catalog items yet."
    override val viewShopCatalogBtn = "View Shop & Catalog"
    override val directionsAndMapBtn = "Map & Directions"
    override val mapUnavailableLabel = "Map Coordinates Unavailable"
    override val chatWithFundiInApp = "In-App Chat with Craftsman"
    override val chatWithOwnerInApp = "In-App Chat with Shop Owner"
    override val fundiBadgeTitle = "ROOMIFY CRAFTSMAN & SERVICE"
    override val shopBadgeTitle = "ROOMIFY MARKET SHOP"
    override val contactInformationTitle = "Contact & Details"
    override val deliveryAvailableShort = "Delivery"
    override val storePickupShort = "Store Pickup"

    // Shops & Craftsmen
    override val shopsHeadingTitle = "Furniture & Home Shops"
    override val mafundiHeadingTitle = "Craftsmen & Service Providers"
    override val noShopsFoundTitle = "No Shops Found"
    override val noShopsFoundSubtitle = "No registered shops match your current search yet."
    override val noFundisFoundMarketTitle = "No Craftsmen Found"
    override val noFundisFoundMarketSubtitle = "No registered craftsmen or services match these filters yet."
    override val completedWorkPortfolioTitle = "Completed Work Portfolio"
    override val completedWorkPortfolioSubtitle = "Recent finished projects from this workshop"
    override val tradeFilterAll = "All"
    override val tradeFilterCarpenter = "Carpenter"
    override val tradeFilterElectrician = "Electrician"
    override val tradeFilterPlumber = "Plumber"
    override val tradeFilterPainter = "Painter"
    override val tradeFilterDecor = "Decor"

    // AI Room Visualizer
    override val aiVisualizerTitle = "AI Room Visualizer"
    override val aiVisualizerSubtitle = "Preview furniture layouts in your room before you buy or custom-order."
    override val uploadRoomPhotoCta = "Upload Room Photo"
    override val aiTemplatesTitle = "Sample Before & After Templates"
    override val aiTemplatesSubtitle = "Tap any room setup to compare Before/After or customize it as a template"
    override val aiBeforeLabel = "Before"
    override val aiAfterLabel = "After"
    override val aiUseTemplateBtn = "Use as Template"
    override val aiTemplateSingleRoom = "Single Room"
    override val aiTemplateSelfContained = "Self-Contained"
    override val aiTemplateLivingRoom = "Living Room"
    override val aiTemplateSingleRoomItems = "4x6 Bed • Study Desk • Curtains"
    override val aiTemplateSelfContainedItems = "5x6 Bed • Wardrobe • Compact Table • Gas Rack"
    override val aiTemplateLivingRoomItems = "3-Seater Sofa • Coffee Table • Carpet • TV Stand"

    // Market Map Labels
    override val marketMapLegendShopsItems = "Shops & Products"
    override val marketMapLegendSponsored = "Sponsored"
    override val marketMapLegendVerified = "Verified"
    override val marketMapSatelliteLabel = "Satellite"
    override val marketMapViewLabel = "Map View"
    override val marketMapOpenBtn = "Open"
    override val marketMapInquireLabel = "Inquire"
    override val marketMapSearchPlaceholder = "Search shops, furniture, craftsmen or area..."
    override val marketMapKindShop = "Shop"
    override val marketMapKindItem = "Product"
    override val marketMapKindFundi = "Craftsman"

    // Supply Onboarding Modal & Listings Management
    override val onboardingModalTitle = "Sell or Join Roomify Market"
    override val onboardingModalSubtitle = "Choose how you want to list items or offer services"
    override val onboardingMovingOutTitle = "Sell Used / Moving-Out Item"
    override val onboardingMovingOutSubtitle = "Post tenant resale furniture directly without a shop account"
    override val onboardingShopTitle = "Register a Furniture Shop"
    override val onboardingShopSubtitle = "Create a verified shop page, catalog, and map pin"
    override val onboardingFundiTitle = "Register as a Craftsman"
    override val onboardingFundiSubtitle = "Showcase your portfolio, take custom orders, and appear on the map"
    override val myListingsEmptyTitle = "You have not posted any listings yet."
    override val postFirstListingBtn = "+ Post Your First Listing"
    override val myListingsHeading = "My Published Listings"
    override val boostListingTitle = "Boost Listing"
    override val boostListingSubtitle = "Place your listing at the top of Market Overview and the Shops Map."
    override val boostConfirmBtn = "Activate Boost"
    override val boostPaymentRefLabel = "Mobile Money Payment Reference"
    override val editListingTitle = "Edit Listing"
    override val deleteListingTitle = "Delete Listing?"
    override fun deleteListingConfirm(title: String) = "Are you sure you want to delete '$title'?"
    override val saveLabel = "Save"
    override val sellerOnboardingTitle = "Set Up Seller Profile"
    override val sellerOnboardingNameLabel = "Shop / Workshop Name"
    override val sellerOnboardingPhoneLabel = "Phone Number"
    override val sellerOnboardingWhatsappLabel = "WhatsApp Number"
    override val sellerOnboardingAreaLabel = "Business Area"
    override val saveAndContinueLabel = "Save & Continue"
    override val closeLabel = "Close"

    // Cross-linking & Local Transport
    override val unfurnishedCalloutTitle = "Furnish Your Space"
    override fun unfurnishedCalloutSubtitle(mtaa: String) = "Browse ready-made furniture, custom fundis & moving-out deals near $mtaa"
    override val recommendedTransportTitle = "Recommended Local Transport"
    override val transportHintBajaji = "Best suited for transport via Bajaji (Three-wheeler)"
    override val transportHintGuta = "Best suited for transport via Guta (Cargo tricycle)"
    override val transportHintKirikuu = "Best suited for transport via Kirikuu / Pickup Truck"

    // Post Furniture / Post Shop / Furniture Choice
    override val postFurnitureTitle = "Post Furniture or Item"
    override val postFurnitureSubtitle = "Reach buyers searching Rooms & Furniture nearby"
    override val postFurnitureMovingOutTitle = "Post Moving-Out Sale Item"
    override val postFurnitureSubmitBtn = "PUBLISH LISTING"
    override val postFurnitureSubmittingBtn = "PUBLISHING..."
    override val postFurnitureMtaaLabel = "Neighborhood / Mtaa"
    override val postFurnitureLeadTimeHint = "Lead Time (e.g. 5–7 days)"
    override val postFurnitureMaterialHint = "Material / Wood Type"
    override val postFurnitureWhatsappLabel = "WhatsApp Number"
    override val postFurnitureSupplySectionTitle = "Supply Type"
    override val postFurniturePricingSectionTitle = "Pricing Mode"
    override val postFurnitureDeliverySectionTitle = "Transport & Delivery"
    override val postFurniturePaymentSectionTitle = "Payment Safety Options"
    override val postShopTitle = "Register Shop / Workshop"
    override val postShopSubmitBtn = "REGISTER SHOP"
    override val postShopSubmittingBtn = "REGISTERING..."
    override val postShopPortfolioLabel = "Completed Work Portfolio Photos"
    override val postShopAddPortfolioBtn = "Add Work Photos"
    override val furnitureChoiceTopTitle = "Furniture & Home Market"
    override val furnitureChoiceHeading = "Looking for Furniture or Decor?"
    override val furnitureChoiceSubheading = "What would you like to do today?"
    override val furnitureChoiceBrowseTitle = "Browse furniture & home items"
    override val furnitureChoiceBrowseSubtitle = "Explore ready-made items, custom craftsmen, and moving-out sales"
    override val furnitureChoicePostTitle = "Sell items or manage my shop"
    override val furnitureChoicePostSubtitle = "Publish furniture, custom orders, or your shop catalog"

    // Rooms-to-Furniture Cross-Link
    override val furnishRoomCalloutTitle = "Furnish This Room"
    override fun furnishRoomCalloutSubtitle(mtaa: String) = "Explore beds, desks & essentials near $mtaa"
    override val furnishRoomCalloutCta = "Explore Market"

    override fun formatWhatsAppProductInquiry(
        ownerName: String,
        title: String,
        price: String,
        area: String,
        reference: String
    ): String = "Hello $ownerName, I saw '$title' on Roomify Market ($price, $area). Ref: $reference. Is it still available?"

    override fun formatWhatsAppShopInquiry(
        name: String,
        area: String,
        isFundi: Boolean,
        reference: String
    ): String = if (isFundi) {
        "Hello $name, I found your craftsmanship profile in $area on Roomify Market. Ref: $reference. I would like to discuss a job."
    } else {
        "Hello $name, I found your shop in $area on Roomify Market. Ref: $reference. Please share available items."
    }

    // Seller Portal Strings
    override val sellerOverview = "Overview"
    override val sellerOrders = "Orders"
    override val sellerMyProducts = "My Products"
    override val sellerMyShop = "My Shop"
    override val sellerPortalTitle = "Seller Portal"

    override val setUpShop = "Set Up Shop"
    override val shareShopWhatsApp = "Share Shop on WhatsApp"
    override val pendingVerification = "Pending Verification"
    override val verifiedShopBadge = "Verified Shop"
    override val onboardingTitle = "Guided 3-Step Setup"
    override val onboardingStep1 = "Complete Shop Profile & Map Pin"
    override val onboardingStep2 = "Add Mobile Money Payout Number"
    override val onboardingStep3 = "Post Your First Product"

    override val totalSales = "Total Sales"
    override val activeOrders = "Active Orders"
    override val customerReach = "Customer Reach"
    override val customerReachSub = "Views, WhatsApp & Calls"
    override val postFirstProductCta = "+ Post Your First Product"

    override val sameAsPhone = "Same as Phone"
    override val emailOptional = "Email (Optional)"
    override val deliveryTermsLabel = "Delivery Terms"
    override val deliveryOptionFreeDar = "Free Delivery in Dar"
    override val deliveryOptionBuyerPays = "Buyer Pays Transport (Kirikuu / Bajaj)"
    override val deliveryOptionUpcountry = "Upcountry / Mikoani Shipping Available"
    override val openingHoursLabel = "Opening Hours"
    override val openingHoursPlaceholder = "Mon–Sat, 8:00 AM – 7:00 PM"
    override val payoutSectionTitle = "Mobile Money Payout Account"
    override val payoutPhoneLabel = "Payout Phone / Lipa Namba"
    override val payoutNameLabel = "Registered Account Name"
    override val tinNumberLabel = "TIN / Business License Number (Optional)"
    override val shopPhotosLabel = "Shop / Showroom Photos"

    override val noProductsListedYet = "No products listed yet"
    override val noProductsListedSubtitle = "Start listing furniture and home goods to reach buyers on Roomify Market."
    override val postProductCta = "+ Post Product"
    override val filterAll = "All"
    override val filterAvailable = "Available"
    override val filterSold = "Sold"
    override val filterBoosted = "Boosted"

    override val totalEarned = "Total Earned"
    override val pendingPayout = "Pending Payout"
    override val ordersAll = "All"
    override val ordersPending = "Pending"
    override val ordersPreparing = "Preparing"
    override val ordersCompleted = "Completed"
    override val paidBadge = "Paid"
    override val pendingPaymentBadge = "Pending Payment"
    override val whatsAppBuyer = "WhatsApp Buyer"
    override val callBuyer = "Call Buyer"
    override val startPreparing = "Start Preparing"
    override val outForDelivery = "Out for Delivery"
    override val markDelivered = "Mark Delivered"
    override val deliveredBadge = "Delivered"
    override val noOrdersYetTitle = "No orders yet"
    override val noOrdersYetSubtitle = "Share your shop link with customers on WhatsApp to start receiving orders."
}

object SwStrings : RoomifyStrings {
    override val appName = "ROOMIFY"
    override val explore = "Gundua"
    override val dashboard = "Dashibodi"
    override val savedRooms = "Vyumba Vilivyohifadhiwa"
    override val myBookings = "Viwango Vyangu"
    override val messages = "Ujumbe"
    override val ownerDashboard = "Dashibodi ya Mmiliki"
    override val postARoom = "Weka Chumba"
    override val adminPanel = "Jopo la Utawala"
    override val account = "AKAUNTI"
    override val search = "TAFUTA"
    override val filters = "Vichujio"
    override val profile = "Wasifu Wangu"
    override val logout = "Ondoka"
    override val loginRegister = "Ingia / Jisajili"
    override val searchPlaceholder = "Tafuta kwa eneo, jina la nyumba au mahali"
    override val monthlyRent = "Kodi ya Mwezi"
    override val beds = "Vitanda"
    override val baths = "Bafu"
    override val area = "Eneo"
    override val available = "Inapatikana"
    override val pending = "Inasubiri"
    override val rented = "Imepangishwa"
    override val propertyDetails = "Maelezo ya Nyumba"
    override val contactOwner = "Wasiliana na Mmiliki"
    override val success = "Mafanikio"
    override val failure = "Imeshindwa"
    override val language = "Lugha"
    override val selectLanguage = "Chagua Lugha"
    override val tagline = "Ufumbuzi wa Vyumba Mahiri"
    override val loading = "Inapakia..."
    override val listYourProperty = "Orodhesha Nyumba Yako"
    override val fillDetailsToGetStarted = "Jaza maelezo hapa chini ili kuanza"
    override val ownerInformation = "Habari za Mmiliki"
    override val propertyLocation = "Mahali pa Nyumba"
    override val basicInformation = "Habari za Msingi"
    override val amenities = "Vifaa"
    override val rulesAndContact = "Sheria na Mawasiliano"
    override val media = "Picha na Video"
    override val addPhotos = "Ongeza Picha"
    override val video = "Video"
    override val contract = "Mkataba"
    override val postProperty = "Weka Nyumba"
    override val ownerFullName = "Jina kamili la mmiliki"
    override val mapLocation = "Mahali kwenye Ramani"
    override val enterManually = "Ingiza kwa Mkono"
    override val streetAddress = "Anwani ya mtaa"
    override val latitude = "Latitudo"
    override val longitude = "Longitudo"
    override val useCurrentLocation = "Tumia Mahali Pangu"
    override val searchAndShowOnMap = "Tafuta na Onyesha kwenye Ramani"
    override val propertyTitle = "Kichwa cha nyumba"
    override val description = "Maelezo"
    override val price = "Bei"
    override val propertyType = "Aina ya Nyumba"
    override val rooms = "Vyumba"
    override val bathrooms = "Bafu"
    override val houseRulesOptional = "Sheria za nyumba (hiari)"
    override val phoneNumber = "Namba ya simu"
    override val emailAddressOptional = "Anwani ya barua pepe (hiari)"
    override val postingYourProperty = "Inaweka nyumba yako…"
    override val mySearches = "Utafutaji Wangu"
    override val imageUnavailable = "Picha haipatikani"
    override val noPropertyImages = "Hakuna picha za nyumba zinazopatikana"
    override val noMatchingProperties = "Hakuna nyumba inayolingana na vigezo ulivyochagua."
    override fun noMatchingPropertiesIn(area: String) = "Hakuna nyumba inayolingana na vigezo katika $area."
    override val invalidCoordinatesWarning = "Kuna nyumba zinazolingana, lakini hazina anwani sahihi za ramani."

    // Auth & Onboarding
    override val welcomeBack = "Karibu Tena"
    override val signInToAccount = "Ingia kwenye akaunti yako"
    override val emailAddress = "Anwani ya Barua Pepe"
    override val email = "Barua Pepe"
    override val password = "Nenosiri"
    override val confirmPassword = "Thibitisha Nenosiri"
    override val forgotPassword = "Umesahau Nenosiri?"
    override val forgot = "Umesahau?"
    override val login = "INGIA"
    override val signIn = "Ingia"
    override val or = "AU"
    override val continueWithGoogle = "Endelea na Google"
    override val guest = "Mgeni"
    override val signUp = "Jisajili"
    override val back = "Rudi"
    override val findYourNextHome = "Tafuta nyumba yako ijayo"
    override val enterDetailsToContinue = "Ingiza maelezo yako ili kuendelea."
    override val createAccount = "Fungua Akaunti"
    override val joinRoomify = "Jiunge na Roomify leo"
    override val fullName = "Jina Kamili"
    override val confirmYourPassword = "Thibitisha nenosiri yako"
    override val registering = "Inajisajili..."
    override val alreadyHaveAccount = "Je, tayari una akaunti?"
    override val selectYourRole = "Chagua Jukumu Lako"
    override val iAmTenant = "Natafuta chumba"
    override val iAmOwner = "Mimi ni mmiliki wa nyumba"
    override val iAmDalali = "Mimi ni dalali wa nyumba"
    override val tenantRole = "Mpangaji"
    override val ownerRole = "Mmiliki"
    override val dalaliRole = "Dalali"
    override val welcomeToRoomify = "Karibu Roomify"
    override val chooseHowToContinue = "Chagua jinsi unavyotaka kuendelea"
    override val propertyOwner = "Mmiliki wa Nyumba"
    override val dalaliAgent = "Dalali / Wakala"
    override val authorizeSupportiveAgent = "Muidhinishe Wakala / Dalali"
    override val addSupportiveAgentDetails = "Idhinisha Wakala"
    override val agentNamePrompt = "Jina Kamili la Wakala"
    override val agentPhonePrompt = "Namba ya Simu"
    override val agentPasswordPrompt = "Nenosiri / PIN"
    override val operatingAreaPrompt = "Eneo la Kazi"
    override val assignToProperties = "Mpe ruhusa kwenye nyumba zangu"
    override val authorizedAgents = "Wakala Walioidhinishwa"
    override val suspendAccess = "Simamisha Upatikanaji"
    override val restoreAccess = "Rudisha Upatikanaji"
    override val revokeAccess = "Batilisha Upatikanaji"
    override val permissions = "Ruhusa"
    override val manageViewingRequests = "Simamia Maombi ya Kutazama"
    override val coordinateBookings = "Ratibu Maombi ya Kupangisha"

    // Sidebar & Preferences & Navigation
    override val myDashboard = "Dashibodi Yangu"
    override val overview = "Muhtasari"
    override val favourites = "Vipendwa"
    override val management = "Usimamizi"
    override val dalaliTools = "Zana za Dalali"
    override val administration = "Utawala"
    override val nearbyMe = "Karibu nami"
    override val preferences = "Vipendeleo"
    override val location = "Mahali"
    override val whatAreYouLookingFor = "Unatafuta nini?"
    override val maxBudget = "Bajeti ya juu"
    override val status = "Hali"
    override val singleRoom = "Chumba Kimoja"
    override val selfContained = "Self-Contained"
    override val apartment = "Ghorofa"
    override val house = "Nyumba"
    override val officeFrame = "Ofisi / Fremu"
    override val applyFilter = "Tumia Chujio"
    override val clearFilter = "Futa Chujio"
    override val clearFilters = "Futa Vichujio"
    override val noPropertiesFound = "Hakuna nyumba zilizopatikana"
    override val tryChangingFilters = "Jaribu kubadilisha mahali, aina ya nyumba, au vichujio vya bajeti."
    override val furnitureHub = "Kituo cha Samani"
    override val furnishYourSpace = "Pamba Nafasi Yako"
    override val accountSettings = "Mipangilio ya Akaunti"
    override val yourLivingSpacePartner = "Mshirika wako wa nafasi ya kuishi"

    // Market Map Strings
    override val marketMapTitle = "Ramani ya Maduka & Bidhaa"
    override val marketMapSubtitle = "Maduka, Mafundi & Bidhaa Tanzania"
    override val marketMapFilters = "Vichujio vya Market"
    override val listingType = "Aina ya Tangazo"
    override val products = "Bidhaa"
    override val shops = "Maduka"
    override val craftsmenAndServices = "Mafundi & Huduma"
    override val categoryProductService = "Aina ya Bidhaa/Huduma"
    override val areaLocation = "Eneo"
    override val minBudget: String get() = "Bajeti ya Chini (${org.com.util.CurrencyManager.selectedCurrency.name})"
    override val verifiedSellersOnly = "Wauzaji Waliothibitishwa Tu"
    override val sponsoredOnly = "Matangazo Yaliyodhaminiwa Tu"
    override val applyMarketFilters = "Tumia Vichujio vya Market"
    override val noMarketResults = "Hakuna Maduka au Bidhaa Zilizopatikana"
    override val tryChangingMarketFilters = "Jaribu kubadilisha eneo, aina ya bidhaa, au bajeti."
    override val upfrontRentLabel = "Kodi ya Mbele"
    // Profile & Settings
    override val accountDetails = "Maelezo ya Akaunti"
    override val editProfileInfo = "Hariri Wasifu"
    override val namePhoneBio = "Jina, Simu, Maelezo"
    override val securitySettings = "Usalama na Mipangilio"
    override val changePassword = "Badilisha Nenosiri"
    override val helpSupport = "Msaada na Usaidizi"
    override val editProfile = "Hariri Wasifu"
    override val saveChanges = "Hifadhi Mabadiliko"
    override val cancel = "Ghairi"
    override val bio = "Maelezo binafsi"
    override val role = "Jukumu"

    // Property & Booking & Chat
    override val bookNow = "Weka Sasa"
    override val amenitiesAndFeatures = "Vifaa na Sifa"
    override val houseRules = "Sheria za Nyumba"
    override val reviews = "Mapitio"
    override val ratings = "Tathmini"
    override val writeAReview = "Andika Mapitio"
    override val share = "Shiriki"
    override val save = "Hifadhi"
    override val unsave = "Ondoa Vipendwa"
    override val bookingDetails = "Maelezo ya Booking"
    override val moveInDate = "Tarehe ya Kuhama"
    override val duration = "Muda"
    override val months = "Miezi"
    override val totalAmount = "Jumla ya Kiasi"
    override val confirmBooking = "Thibitisha Booking"
    override val typeMessage = "Andika ujumbe..."
    override val send = "Tuma"

    // Furniture & Shops & AI Planner
    override val furnitureCatalog = "Katalogi ya Samani"
    override val postFurniture = "Weka Samani"
    override val postShop = "Weka Duka"
    override val spacePlanner = "Mpangaji wa Nafasi"
    override val aiRoomArranger = "AI Room Visualizer"
    override val arrangeRoom = "Panga Chumba"
    override val dimensions = "Vipimo"
    override val itemTitle = "Jina la Kitu"
    override val category = "Kipengele"

    override val catAll = "Zote"
    override val catFurniture = "Samani"
    override val catDecor = "Mapambo"
    override val catPlants = "Maua na Mimea"
    override val catLighting = "Taa na Mwanga"
    override val catHomeAppliances = "Vifaa vya Nyumbani"
    override val catBedsMattresses = "Vitanda na Magodoro"
    override val catSofasSeating = "Sofa na Viti"
    override val catTablesDesks = "Meza na Madawati"
    override val catWardrobesStorage = "Kabati na Hifadhi"
    override val catWardrobesTablesDesks = "Makabati, Meza na Dawati"
    override val catCurtainsCarpets = "Pazia na Mazulia"
    override val catKitchenware = "Vifaa vya Jikoni"
    override val catBathroomSanitary = "Vifaa vya Bafuni na Usafi"
    override val catElectronicsAppliances = "Vifaa vya Umeme vya Ndani"
    override val catOfficeWorkspace = "Ofisi na Fremu"
    override val catOfficeFrameSetup = "Vifaa vya Ofisi na Fremu"
    override val catCraftsmenServices = "Mafundi na Huduma"

    // Dashboard & Analytics & Actions
    override val totalRevenue = "Mapato Yote"
    override val activeListings = "Orodha Zinazofanya Kazi"
    override val totalTenants = "Wapangaji Wote"
    override val totalBookings = "Bookings Zote"
    override val recentActivity = "Shughuli za Hivi Karibuni"
    override val viewAll = "Tazama Zote"
    override val action = "Hatua"
    override val approve = "Thibitisha"
    override val reject = "Kataa"
    override val delete = "Futa"
    override val edit = "Hariri"
    override val all = "Zote"

    override val selectPropertyLocation = "Chagua Mahali pa Nyumba"
    override val myCurrentLocation = "Mahali Pangu"
    override val confirmLocation = "THIBITISHA MAHALI"
    override val noLocationSelected = "Bado hujachagua mahali"
    override val resolvingLocation = "Inatafuta anwani..."
    override val locationResolved = "Mahali Pamewahi Kuwekwa"
    override val couldNotResolvePlaceName = "Anwani haikupatikana, jaza Mkoa, Wilaya na Mtaa kwa mkono."
    override val gpsUnavailable = "GPS haipatikani, tafadhali chagua kwenye ramani."
    override val distanceToMainRoad = "Umbali wa Barabara Kuu"
    override val roadside = "Barabarani"
    override val sharedFacilities = "Huduma za Pamoja za Nyumba"
    override val roomConditionTags = "Hali na Mpangilio wa Chumba"
    override val tiledFloor = "Sakafu ya Tiles"
    override val ceilingFan = "Feni ya Dari"
    override val goodVentilation = "Uingizaji Mzuri wa Hewa"
    override val basicUnfurnished = "Bila Samani (Kawaida)"
    override val totalUpfrontRent = "Jumla ya Kodi ya Advance"
    override val monthlyRentLabel = "Kodi ya Mwezi"
    override val photosUploadedLabel = "Picha Zilizochaguliwa"
    override val videoUploadedLabel = "Video Imechaguliwa"
    override val contractUploadedLabel = "Mkataba Umechaguliwa"
    override val replaceLabel = "Badilisha"
    override val removeLabel = "Ondoa"
    override val viewLabel = "Tazama"
    override val summaryOfListing = "Muhtasari wa Tangazo"
    override val verifiedConfirmed = "Imethibitishwa"
    override val notConfirmed = "Haijathibitishwa"

    // Fundi Service Requests
    override val findFundiTitle = "Tafuta Fundi Aliyethibitishwa"
    override val findFundiSubtitle = "Chagua huduma kuona mafundi wa karibu kwa umbali, ubora na uthibitisho"
    override val myServiceRequests = "Maombi Yangu ya Huduma"
    override val myServiceRequestsSubtitle = "Fuatilia bei, kazi zinazoendelea na kutoa alama"
    override val incomingServiceRequests = "Maombi ya Kazi"
    override val requestService = "Omba Huduma"
    override val quickRequestTitle = "Ombi la Haraka (Mafundi 3 wa Karibu)"
    override val quickRequestDesc = "Tuma kazi kwa mafundi 3 waliothibitishwa wa karibu — wa kwanza kukubali atapata kazi."
    override val sendQuickRequest = "Tuma Ombi la Haraka"
    override val serviceCategoryPlumber = "Fundi Bomba"
    override val serviceCategoryElectrician = "Fundi Umeme"
    override val serviceCategoryCarpenter = "Seremala"
    override val serviceCategoryPainter = "Fundi Rangi"
    override val serviceCategoryDecor = "Mapambo"
    override val verifiedFundisOnly = "Waliothibitishwa Tu"
    override val jobDescriptionLabel = "Maelezo ya Kazi"
    override val jobAddressLabel = "Anwani ya Kazi"
    override val preferredDateLabel = "Tarehe Unayopendelea (mf. 2026-12-28)"
    override val optionalBudgetLabel: String get() = "Makadirio ya Bei (${org.com.util.CurrencyManager.selectedCurrency.name}, hiari)"
    override val attachJobPhotos = "Weka Picha (hiari)"
    override val submitServiceRequest = "Tuma Ombi"
    override val noFundisFoundTitle = "Hakuna Fundi Aliyepatikana"
    override val noFundisFoundSubtitle = "Jaribu huduma nyingine au ondoa kichujio cha Waliothibitishwa Tu."
    override val noRequestsFoundTitle = "Bado hakuna maombi ya kazi"
    override val noRequestsFoundSubtitle = "Wateja watakapokuomba huduma, maombi yao yataonekana hapa."
    override val acceptRequest = "Kubali"
    override val declineRequest = "Kataa"
    override val counterOfferLabel = "Pendekeza Bei"
    override val startJobLabel = "Anza Kazi"
    override val completeJobLabel = "Maliza Kazi"
    override val cancelRequestLabel = "Ghairi Ombi"
    override val confirmCompletionLabel = "Thibitisha Kukamilika"
    override val rateFundiLabel = "Toa Alama"
    override val agreedPriceLabel = "Bei Iliyokubaliwa"
    override val quotedPriceLabel = "Bei Iliyotajwa"
    override val rateCardsLabel = "Orodha ya Bei"
    override val chatWithFundi = "Chat"
    override val statusRequested = "Imeombwa"
    override val statusAccepted = "Imekubaliwa"
    override val statusInProgress = "Inaendelea"
    override val statusCompleted = "Imekamilika"
    override val statusDeclined = "Imekataliwa"
    override val statusCancelled = "Imeghairiwa"
    override val dismissLabel = "Funga"

    // Property Posting Wizard (Phase 7)
    override val postChooseTypeTitle = "Unatangaza nini?"
    override val postChooseTypeSubtitle = "Chagua aina moja ili kuanza hatua rahisi"
    override val postOneRoomTitle = "Chumba kimoja"
    override val postOneRoomExample = "mf. Chumba kimoja, master, fleti, nyumba nzima, au fremu"
    override val postBuildingTitle = "Jengo"
    override val postBuildingExample = "mf. Ghorofa au nyumba yenye vyumba vingi na floor tofauti"
    override val postStepBasics = "Taarifa Msingi"
    override val postStepBasicsSubtitle = "Aina, kodi, advance, eneo na simu"
    override val postStepPhotos = "Picha"
    override val postStepPhotosSubtitle = "Weka angalau picha 3 (ya kwanza ni cover)"
    override val postStepReviewPublish = "Kagua na Chapisha"
    override val postStepReviewSubtitle = "Angalia muonekano na uchapishe"
    override val moreDetailsOptional = "Maelezo zaidi (hiari)"
    override val moreDetailsHint = "LUKU, muda wa geti, maegesho, kichwa, ada ya kuona na huduma"
    override val contactPhoneRequiredLabel = "Namba ya Simu ya Mawasiliano *"
    override val contactPhonePlaceholder = "mf. 0712345678"
    override val minPhotosRequirement = "Weka angalau picha 3. Picha ya kwanza itatumika kama cover."
    override val coverPhotoBadge = "Cover"
    override val setAsCoverLabel = "Fanya Cover"
    override val addMorePhotosLabel = "Ongeza Picha"
    override val optionalExtrasLabel = "Video na Mkataba wa Kupangisha (Hiari)"
    override val livePreviewTitle = "Muonekano wa Tangazo"
    override val publishSummaryTitle = "Muhtasari wa Kuchapisha"
    override val photosCountLabel = "Picha"
    override val errCategoryRequired = "Tafadhali chagua aina ya nyumba."
    override val errRentRequired = "Weka kodi sahihi ya mwezi inayozidi 0."
    override val errAdvanceRequired = "Chagua muda sahihi wa advance."
    override val errRegionRequired = "Tafadhali chagua mkoa."
    override val errDistrictRequired = "Tafadhali chagua wilaya."
    override val errMtaaRequired = "Tafadhali andika mtaa au eneo."
    override val errMapLocationRequired = "Tafadhali weka eneo kwenye ramani."
    override val pinLocationOnMapLabel = "Weka Eneo Kwenye Ramani"
    override val changeMapPinLabel = "Badili Eneo"
    override val locationPinnedBadge = "Imewekwa Kwenye Ramani"
    override val tapToPinOnMapSubtitle = "Gusa kuchagua eneo sahihi kwenye ramani"
    override val errPhoneRequired = "Weka namba sahihi ya simu (angalau tarakimu 9)."
    override val errViewingFeeRequired = "Weka ada ya kuona nyumba inayozidi 0."
    override val errMinPhotosRequired = "Tafadhali weka angalau picha 3 kabla ya kuendelea."
    override val errOwnerAuthRequired = "Thibitisha kuwa una idhini ya kutangaza mali hii."

    // Building Flow (Phase 7 Step 2)
    override val postBuildingStep1Title = "Taarifa za Jengo na Ghorofa"
    override val postBuildingStep1Subtitle = "Jina, idadi ya floor, eneo, advance na simu"
    override val postBuildingStep2Title = "Floor na Jedwali la Vyumba"
    override val postBuildingStep2Subtitle = "Weka aina za vyumba, kodi kwa kila floor na hariri kwa pamoja"
    override val postBuildingStep3Title = "Sifa kwa Aina ya Chumba"
    override val postBuildingStep3Subtitle = "Jaza sifa mara moja kwa kila aina — zitatumika kwa vyumba husika tu"
    override val postBuildingStep4Title = "Picha na Chapisha"
    override val postBuildingStep4Subtitle = "Picha za jengo, muonekano na muhtasari"
    override val buildingNameLabel = "Jina la Jengo / Complex *"
    override val buildingNamePlaceholder = "mf. Mikocheni Plaza Apartments"
    override val numberOfFloorsLabel = "Idadi ya Floor *"
    override val floorLabel = "Floor"
    override val allFloorsLabel = "Floor Zote"
    override val unitPrefixLabel = "Kiambishi cha Namba"
    override val unitPrefixPlaceholder = "mf. A- (hiari)"
    override val copyFloor1ToAllLabel = "Nakili Floor 1 kwa floor zote"
    override val addRoomTypeLabel = "Ongeza Aina ya Chumba"
    override val roomCountLabel = "Vyumba"
    override val unitTableTitle = "Jedwali la Vyumba na Hariri Kwa Pamoja"
    override val unitTableSubtitle = "Weka kasa au gusa chumba chochote kuona beji, kuhariri au kuchagua"
    override val bulkEditLabel = "Hariri Kwa Pamoja"
    override val applyToSelectedLabel = "Weka kwa Vilivyochaguliwa"
    override val selectAllLabel = "Chagua Vyote"
    override val clearSelectionLabel = "Ondoa"
    override val detailsPerTypeTitle = "Sifa za Kila Aina ya Chumba"
    override val detailsPerTypeSubtitle = "Weka sifa mara moja kwa kila aina ya chumba kilichopo kwenye jengo"
    override val floorsCountLabel = "Floor"
    override val unitsCountLabel = "Vyumba"
    override val errBuildingNameRequired = "Tafadhali andika jina la jengo."
    override val errFloorsRequired = "Jengo lazima liwe na angalau floor 1."
    override val errBuildingUnitsRequired = "Ongeza angalau aina moja ya chumba chenye idadi 1 au zaidi."
    override val errFloorRentRequired = "Weka kodi sahihi ya mwezi (zaidi ya 0) kwa kila aina ya chumba."

    // Media Attachment & Draft Retry (Phase 7 Step 3)
    override val draftSavedRetryTitle = "Imehifadhiwa kama Rasimu (Draft) — upakiaji haujakamilika"
    override val draftSavedRetrySubtitle = "Taarifa zako zimehifadhiwa salama kama rasimu. Bonyeza hapa chini kujaribu tena kupakia faili zilizoshindwa na kuchapisha."
    override val retryUploadPublishLabel = "Jaribu Tena Kupakia na Chapisha"
    override val uploadProgressTitle = "Inapakia picha/video na kuchapisha"
    override val uploadStatePending = "Inasubiri"
    override val uploadStateUploading = "Inapakia"
    override val uploadStateDone = "Imekamilika"
    override val uploadStateFailed = "Imeshindwa"
    override val extraUnitPhotosLabel = "Picha za ziada"
    override val buildingSharedPhotosNote = "Picha na video za jengo huonekana kwenye kila chumba moja kwa moja. Unaweza kuongeza picha za ziada kwa chumba maalum kwenye Hatua ya 2 (hiari)."

    // Property Posting Wizard Full Strings & Validation (Phase 7 Step 4)
    override val wizardContinue = "Endelea"
    override val wizardSaveDraft = "Hifadhi Rasimu"
    override val wizardDraftShort = "Rasimu"
    override val wizardPublishListing = "Chapisha Tangazo"
    override val wizardPublishShort = "Chapisha"
    override val wizardRetryShort = "Jaribu Tena"
    override val wizardSubmitting = "Inatuma..."
    override val wizardSavingShort = "Inahifadhi..."
    override val wizardUploadingMedia = "Inapakia picha/video..."
    override val wizardGoToDashboard = "Nenda Dashibodi"
    override val wizardSuccessTitle = "Hongera! Tangazo Limechapishwa"
    override val wizardSuccessDefaultMessage = "Mali yako imehifadhiwa kikamilifu kwenye ROOMIFY."
    override val wizardDeleteLabel = "Futa"
    override val step1CategoryTitle = "1. Aina ya Chumba / Nyumba"
    override val step1CategorySubtitle = "Chagua aina inayoelezea chumba chako"
    override val step2RentAdvanceTitle = "2. Kodi na Advance"
    override val step2RentAdvanceSubtitle = "Weka kodi ya mwezi na miezi ya advance"
    override val monthlyRentRequiredLabel: String get() = "Kodi ya Mwezi (${org.com.util.CurrencyManager.selectedCurrency.name}) *"
    override val advanceDurationLabel = "Muda wa Advance (Miezi):"
    override val rentAdvancePeriodLabel = "Muda wa Kodi ya Mbele (Advance)"
    override val advance1Month = "Mwezi 1"
    override val advance3Months = "Miezi 3"
    override val advance6Months = "Miezi 6"
    override val advance12Months = "Miezi 12"
    override val advanceCustom = "Nyingine"
    override val customAdvanceMonthsLabel = "Idadi ya Miezi ya Advance"
    override val step3LocationPhoneTitle = "3. Eneo Kwenye Ramani na Simu"
    override val contactPhoneHelper = "Namba ambayo wapangaji watakupigia au kukutumia ujumbe"
    override val listingTitleOptionalLabel = "Kichwa cha Tangazo (Hiari)"
    override val shortDescriptionOptionalLabel = "Maelezo Mafupi (Hiari)"
    override val buildingDescriptionOptionalLabel = "Maelezo ya Jengo (Hiari)"
    override val distanceFromRoadLabel = "Umbali Kutoka Barabara Kuu (mita)"
    override val viewingFeeLabel = "Ada ya Kuona Nyumba:"
    override val viewingFeeFree = "Bure"
    override val viewingFeePaid = "Inalipiwa"
    override val viewingFeeFreeDirect = "Bure (Moja kwa moja na Mmiliki)"
    override val viewingFeeAmountLabel: String get() = "Kiasi cha Ada (${org.com.util.CurrencyManager.selectedCurrency.name})"
    override val viewingFeeQuestionTitle = "Kuna ada ya kuona vyumba?"
    override val viewingFeeQuestionSubtitle = "Ada ya dalali au ya kutembelea jengo"
    override val buildingOptionalDetailsSubtitle = "Maelezo ya jengo, umbali barabarani na ada ya kuona"
    override val optionalMediaSubtitle = "Video fupi au mkataba wa mfano (si lazima)"
    override val addVideoButton = "+ Ongeza Video"
    override val addLeaseContractButton = "+ Ongeza Mkataba"
    override val livePreviewSingleSubtitle = "Hivi ndivyo wapangaji watakavyoona tangazo lako"
    override val livePreviewBuildingSubtitle = "Hivi ndivyo jengo lako na vyumba vyake vitaonekana"
    override val newBuildingPlaceholder = "Jengo Jipya"
    override val ownerAuthorizationCheckbox = "Ninatangaza kama mmiliki au mwakilishi aliyeidhinishwa."
    override val buildingComplexLabel = "Jengo / Complex"
    override val singleRoomListingLabel = "Tangazo Moja"
    override val summaryPropertyType = "Aina ya Mali:"
    override val summaryLocation = "Eneo / Mahali:"
    override val summaryRoadDistance = "Umbali Barabarani:"
    override val summaryAdvanceDuration = "Muda wa Advance:"
    override val summaryViewingFee = "Ada ya Kuona Nyumba:"
    override val summaryOwnerAuth = "Idhini ya Mmiliki:"
    override val summaryAuthorized = "Imethibitishwa"
    override val summaryNotConfirmed = "Haijathibitishwa"
    override val editUnitTitlePrefix = "Hariri Chumba"
    override val unitLabelField = "Namba / Jina la Chumba"
    override val monthlyRentTzsLabel: String get() = "Kodi ya Mwezi (${org.com.util.CurrencyManager.selectedCurrency.name})"
    override val advanceMonthsField = "Miezi ya Advance"
    override val availabilityStatusLabel = "Hali ya Upatikanaji:"
    override val saveUnitChangesLabel = "Hifadhi Mabadiliko"
    override val searchUnitPlaceholder = "Tafuta namba ya chumba au aina (mf. 101, A-202)..."
    override val newRentTzsLabel: String get() = "Kodi Mpya (${org.com.util.CurrencyManager.selectedCurrency.name})"
    override val changeTypeLabel = "Badili Aina"
    override val noMatchingUnitsMessage = "Hakuna vyumba vinavyolingana na utafutaji."
    override val sharedAmenitiesOptionalLabel = "Huduma za Pamoja za Jengo (Hiari)"
    override val selectOptionalRoomFeaturesHint = "Chagua sifa za ziada za chumba (Hiari)"
    override val constraintSharedToiletTitle = "Uwiano wa Choo cha Pamoja"
    override val constraintSharedToiletSubtitle = "Idadi ya vyumba vinavyotumia choo kimoja"
    override val constraintElectricityTitle = "Umeme (LUKU)"
    override val constraintElectricitySubtitle = "Mita ya pamoja au sub-meter"
    override val constraintGateCurfewTitle = "Muda wa Kufunga Geti"
    override val constraintGateCurfewSubtitle = "Sheria ya muda wa geti"
    override val constraintWaterSourceTitle = "Chanzo cha Maji"
    override val constraintWaterSourceSubtitle = "Maji yanayopatikana"
    override val constraintLandlordResidentTitle = "Mwenye Nyumba Anaishi Hapo?"
    override val constraintLandlordResidentSubtitle = "Je, mmiliki anaishi kwenye jengo hili?"
    override val constraintIndependentLukuTitle = "LUKU ya Kujitegemea"
    override val constraintIndependentLukuSubtitle = "Mpangaji ana mita yake pekee ya umeme"
    override val constraintTilesGypsumTitle = "Tiles na Gypsum Ceiling"
    override val constraintTilesGypsumSubtitle = "Chumba kina sakafu ya tiles na gypsum"
    override val constraintWardrobeTitle = "Kabati la Nguo (Wardrobe)"
    override val constraintWardrobeSubtitle = "Kuna kabati la ukutani la kuhifadhia nguo"
    override val constraintWaterBackupTitle = "Akiba ya Maji (Tanki / Kisima)"
    override val constraintWaterBackupSubtitle = "Kuna maji ya akiba maji yanapokata"
    override val constraintFencedTitle = "Nyumba Ina Uzio / Fensi"
    override val constraintFencedSubtitle = "Eneo limezungukwa na ukuta au fensi yenye geti"
    override val constraintParkingTitle = "Maegesho ya Gari (Parking)"
    override val constraintParkingSubtitle = "Kuna nafasi salama ya kuegesha gari"
    override val constraintSeparateKitchenTitle = "Jiko la Kujitegemea"
    override val constraintSeparateKitchenSubtitle = "Kuna chumba cha jiko ndani"
    override val constraintToiletsCountTitle = "Idadi ya Vyoo / Bafu"
    override val constraintToiletsCountSubtitle = "Vyoo vilivyopo ndani kwa kila sehemu"
    override val constraintBedroomsTitle = "Vyumba vya Kulala"
    override val constraintBedroomsSubtitle = "Jumla ya vyumba vya kulala"
    override val constraintBathroomsTitle = "Mabafu / Vyoo"
    override val constraintBathroomsSubtitle = "Jumla ya mabafu na vyoo"
    override val constraintMasterBedroomsTitle = "Vyumba Master"
    override val constraintMasterBedroomsSubtitle = "Vyumba vyenye choo ndani"
    override val constraintFurnishingTitle = "Hali ya Samani"
    override val constraintFurnishingSubtitle = "Chagua hali ya samani za ndani"
    override val constraintGeneratorTitle = "Jenereta ya Akiba"
    override val constraintGeneratorSubtitle = "Umeme wa dharura upo"
    override val constraintAcTitle = "Kiyoyozi (AC)"
    override val constraintAcSubtitle = "AC imefungwa ndani"
    override val constraintStandaloneTitle = "Nyumba Inajitegemea (Standalone)"
    override val constraintStandaloneSubtitle = "Nyumba ina uwanja wake pekee"
    override val constraintServantQuarterTitle = "Nyumba ya Mtumishi (SQ)"
    override val constraintServantQuarterSubtitle = "Kuna nyumba ndogo ya pembeni ya mtumishi"
    override val constraintParkingCapacityTitle = "Uwezo wa Maegesho ya Magari"
    override val constraintParkingCapacitySubtitle = "Idadi ya magari yanayotosha uwanjani"
    override val constraintSpaceTypeTitle = "Aina ya Eneo la Biashara"
    override val constraintSpaceTypeSubtitle = "Fremu ya biashara, ofisi au godown"
    override val constraintElectricityPhaseTitle = "Awamu ya Umeme"
    override val constraintElectricityPhaseSubtitle = "Single Phase kwa kawaida, Three Phase kwa mitambo"
    override val constraintMainRoadTitle = "Inatazamana na Barabara Kuu"
    override val constraintMainRoadSubtitle = "Ina mwonekano mzuri moja kwa moja barabarani"
    override val constraintPrivateToiletTitle = "Choo cha Ndani"
    override val constraintPrivateToiletSubtitle = "Kina choo cha pekee ndani ya ofisi au fremu"
    override val constraintTaxesIncludedTitle = "Kodi Inajumuisha Kodi za Serikali"
    override val constraintTaxesIncludedSubtitle = "VAT au withholding tax imejumuishwa kwenye bei"
    override val errFloorCountRequired = "Idadi ya vyumba lazima iwe angalau 1."
    override val errCompleteStep1 = "Tafadhali jaza sehemu zote za lazima kwenye Hatua ya 1."
    override val errCompleteBuildingStep1 = "Tafadhali jaza taarifa za msingi za jengo na eneo kwenye ramani (Hatua ya 1)."
    override val errCompleteBuildingStep2 = "Tafadhali weka idadi sahihi na kodi ya mwezi kwa kila aina ya chumba (Hatua ya 2)."
    override val errCompleteBuildingStep4 = "Tafadhali weka angalau picha 3 za jengo na thibitisha idhini ya mmiliki."
    override val errSignInToPublish = "Lazima uingie kwenye akaunti yako ili kuchapisha tangazo."
    override val errDeletePropertyFailed = "Imeshindwa kufuta mali."
    override val errSaveDraftFailed = "Imeshindwa kuhifadhi rasimu."
    override val errUnexpectedPublish = "Hitilafu isiyotarajiwa imetokea wakati wa kuchapisha."
    override val statusSavingDraft = "Inahifadhi rasimu..."
    override val statusPublishingListing = "Inachapisha tangazo..."
    override val statusPublishingBuilding = "Inachapisha jengo..."
    override fun monthsCountText(months: Int) = if (months == 1) "Mwezi 1" else "Miezi $months"
    override fun advanceMonthsBadge(months: Int) = "Advance miezi $months"
    override fun appliesOnlyToCategory(category: String) = "Hutumika kwa vyumba vya $category pekee"
    override fun statusUploadingPhotos(count: Int, isBuilding: Boolean) =
        if (isBuilding) "Inapakia picha za jengo ($count)..." else "Inapakia picha ($count)..."
    override fun statusUploadingVideo(percent: Int, isBuilding: Boolean) =
        if (isBuilding) "Inapakia video ya jengo... $percent%" else "Inapakia video... $percent%"
    override fun statusUploadingContract() = "Inapakia mkataba wa pango..."
    override val yesLabel = "Ndiyo"
    override val noLabel = "Hapana"
    override val roomSittingRoomLabel = "Sebule na Chumba"
    override val notSetLabel = "Haijawekwa"
    override val perMonthShort = "/ mwezi"
    override val reservedLabel = "Imehifadhiwa"
    override val quickAmenitiesList = listOf("Maji ya DAWASA (24/7)", "Akiba ya Maji (Simtank)", "Uzio wa Nyumba (Fence)", "Ulinzi wa Pamoja (24/7)", "Maegesho ya Magari (Parking)", "WiFi")
    override val furnishingOptionsList = listOf("Bila Samani", "Kiasi", "Kamilifu")
    override fun buildingUnitsSummary(count: Int) = "Jengo / Complex (Vyumba $count)"
    override fun statusUploadingUnitPhotos(unitLabel: String) = "Inapakia picha za ziada za chumba $unitLabel..."

    // Roomify Market Sidebar & Unified Navigation
    override val marketTitle = "Roomify Market"
    override val marketSidebarSubtitle = "Pamba Nyumba Yako"
    override val marketNavOverview = "Muhtasari"
    override val marketNavProducts = "Bidhaa"
    override val marketNavShopsMafundi = "Maduka & Mafundi"
    override val marketNavMap = "Ramani ya Maduka"
    override val marketNavAiVisualizer = "AI Panga Chumba"
    override val marketNavMyListings = "Bidhaa Zangu"
    override val marketNavSellerWorkspace = "Dashibodi ya Muuzaji"
    override val marketNavFundiWorkspace = "Eneo la Fundi"
    override val marketRoomsHubLabel = "VYUMBA & NYUMBA"
    override val backToRoomsTitle = "Rudi kwenye Vyumba"
    override val backToRoomsSubtitle = "Tafuta Chumba au Nyumba"
    override val backToDashboard = "Rudi Kwenye Dashibodi"
    override val marketSidebarEyebrow = "SOKO LA ROOMIFY"
    override val backToOverview = "Rudi Kwenye Muhtasari"
    override val sellOrRegisterFundiCta = "Uza Bidhaa / Jisajili kama Fundi"
    override val customerPanel = "Paneli ya Mteja"
    override val dalaliDashboard = "Dashibodi ya Dalali"
    override val marketLocationPlaceholder = "Mwenge, Sinza, Kariakoo, UDSM..."
    override val marketTrustAndDelivery = "Uaminifu & Usafiri"
    override val marketChipReadyMade = "Tayari Dukani"
    override val marketChipCustomFundi = "Kwa Oda / Kuchongesha"
    override val marketChipUsedMovingOut = "Vitu vya Kuhama"
    override val marketChipShops = "Maduka"
    override val marketChipMafundi = "Mafundi"
    override val marketChipVerifiedShop = "Duka / Fundi Imethibitishwa"
    override val marketChipFreeDelivery = "Usafiri Bure"
    override val marketChipPayOnDelivery = "Lipa Mzigo Ukifika"
    override val marketChipInstallments = "Lipa Kidogo Kidogo"
    override val marketNearbySubtitle = "Gundua maduka na samani za karibu"
    override val marketBudgetShortPlaceholder: String get() = if (org.com.util.CurrencyManager.selectedCurrency == org.com.util.Currency.USD) "Bajeti USD (mf. 100)" else "Bajeti TZS (mf. 300k)"
    override val marketResultsSuffix = "matokeo"
    override val marketAvailableSuffix = "Zinapatikana"
    override val marketConnectionIssue = "Tatizo la Mtandao"
    override val marketSellShortCta = "+ Uza"
    override val marketRefreshCta = "Onyesha Upya"
    override val marketPostItemShortCta = "+ Weka Bidhaa"
    override val marketEmptyOverviewSubtitle = "Hakuna bidhaa za hivi karibuni kwa sasa. Onyesha upya kupakia tena au weka bidhaa sokoni."
    override val marketKitViewItemsCta = "Ona Bidhaa"
    override val marketKitBuyCta = "Nunua Kifurushi"
    override val marketQuickMap = "Ramani ya Maduka"
    override val marketQuickShops = "Maduka"
    override val marketQuickMafundi = "Mafundi"
    override val marketQuickAiVisualizer = "Panga Chumba AI"
    override val marketMapBackPill = "← Soko"
    override val marketMapErrorTitle = "Tatizo la Muunganisho"
    override val marketMapErrorSubtitle = "Imeshindikana kupakia bidhaa kwa sasa."
    override val marketMapRetryCta = "Jaribu Tena"
    override val marketMapEmptyTitle = "Hakuna Bidhaa Zilizopatikana"
    override val marketMapClearFilterCta = "Futa Chujio"

    // Market Overview
    override val marketHeroBadge = "SOKO LA ROOMIFY"
    override val marketHeroTitle = "Pamba Nyumba Yako"
    override val marketHeroSubtitle = "Gundua maduka ya samani yaliyothibitishwa, mafundi hodari, na vifurushi vya kuhamia."
    override val marketHeroSearchPlaceholder = "Tafuta vitanda, sofa, maduka au mafundi..."
    override val marketSellerSummaryTitle = "Muhtasari wa Muuzaji"
    override val marketFeaturedTitle = "Bidhaa Zilizoangaziwa"
    override val marketSponsoredBadge = "Imedhaminiwa"
    override val marketRecentProductsTitle = "Bidhaa Mpya"
    override val marketMetricYourItems = "Bidhaa Zako"
    override val marketMetricViews = "Mitazamo"
    override val marketMetricWhatsApp = "WhatsApp"
    override val marketMetricCalls = "Simu"
    override val marketMetricInquiries = "Maulizo"
    override val marketStarterPacksTitle = "Vifurushi vya Kuhamia"
    override val marketStarterPacksSubtitle = "Vifurushi vilivyopangwa kwa aina ya chumba"
    override val marketPackSingleRoom = "Kifurushi cha Chumba Kimoja"
    override val marketPackSingleRoomDesc = "Kitanda 4x6, godoro, pazia na meza ndogo"
    override val marketPackSelfContained = "Kifurushi cha Self-Contained"
    override val marketPackSelfContainedDesc = "Kitanda 5x6, kabati, dawati na jiko la gesi"
    override val marketPackLivingRoom = "Kifurushi cha Sebule"
    override val marketPackLivingRoomDesc = "Sofa, meza ya kati, zulia na stendi ya TV"
    override val marketPackEstimatedTotal = "Makadirio"
    override val marketPackBrowseItems = "Angalia Bidhaa za Kifurushi"

    // Products & Filters
    override val marketSearchBarPlaceholder = "Tafuta vitanda, sofa, meza, maduka..."
    override val clearSearch = "Futa Utafutaji"
    override val marketSearchProductsPlaceholder = "Tafuta samani, mapambo, bidhaa..."
    override val marketAllAreas = "Maeneo Yote"
    override val marketAreaLabel = "Eneo"
    override val marketMinPricePlaceholder: String get() = if (org.com.util.CurrencyManager.selectedCurrency == org.com.util.Currency.USD) "Kuanzia USD" else "Kuanzia TZS"
    override val marketMaxPricePlaceholder: String get() = if (org.com.util.CurrencyManager.selectedCurrency == org.com.util.Currency.USD) "Hadi USD" else "Hadi TZS"
    override val marketMaxBudgetPlaceholder: String get() = if (org.com.util.CurrencyManager.selectedCurrency == org.com.util.Currency.USD) "mf. 100" else "mf. 200,000"
    override val marketSupplyFilterLabel = "Aina ya Bidhaa"
    override val marketNoProductsTitle = "Hakuna Bidhaa Zilizopatikana"
    override val marketNoProductsListedYet = "Hakuna Bidhaa Zilizowekwa Bado"
    override val marketNoProductsSubtitle = "Jaribu kubadilisha vichujio au tafuta kwa jina tofauti la bidhaa."
    override val marketClearAllFilters = "Futa Vichujio Vyote"
    override val marketInStockLabel = "Ipo Dukani"
    override val marketOutOfStockLabel = "Imeisha"
    override fun marketItemsAvailableCount(count: Int) = "$count zinapatikana"

    // Supply Types, Pricing Modes, Transport & Trust Badges
    override val supplyTypeReadyMade = "Tayari Dukani"
    override val supplyTypeCustomFundi = "Kwa Oda / Kuchongesha"
    override val supplyTypeUsedMovingOut = "Vitu vya Kuhama"
    override val priceModeFixed = "Bei Kamili"
    override val priceModeNegotiable = "Bei ya Maelewano"
    override val priceModeStartingFrom = "Kuanzia"
    override fun formatStartingFrom(formattedAmount: String) = "Kuanzia $formattedAmount"
    override val leadTimeLabel = "Muda wa Kutengeneza"
    override val materialTypeLabel = "Aina ya Mbao / Malighafi"
    override val transportAndDeliveryTitle = "Usafiri & Uwasilishaji"
    override val deliveryFreeBadge = "Usafiri Bure"
    override val deliveryBuyerCoversBadge = "Usafiri kwa Mnunuzi"
    override val assemblyIncludedBadge = "Fundi Anafunga"
    override val recommendedTransportLabel = "Usafiri Unaopendekezwa"
    override val transportBajaji = "Bajaji"
    override val transportGuta = "Guta"
    override val transportKirikuu = "Kirikuu / Pickup"
    override val physicalShopVerifiedBadge = "Duka / Fundi Imethibitishwa"
    override val workshopVerifiedShort = "Imethibitishwa"
    override val payOnDeliveryBadge = "Lipa Mzigo Ukifika"
    override val installmentsAcceptedBadge = "Lipa Kidogo Kidogo"
    override val approxDistanceSuffix = "km kutoka ulipo"
    override val neighborhoodsLabel = "Mtaa"
    override val totalPriceLabel = "Bei"
    override val quantityLabel = "Idadi"
    override val viewDetailsShort = "Tazama"
    override val markSoldLabel = "Weka Imeuzwa"
    override val markAvailableLabel = "Weka Inapatikana"
    override val chatLabel = "Soga"
    override val whatsappLabel = "WhatsApp"
    override val callNowLabel = "Piga Simu"
    override val openShopLabel = "Fungua Duka"
    override val soldByLabel = "Inauzwa na"
    override val productDescriptionTitle = "Maelezo ya Bidhaa"
    override val tryInRoomAiTitle = "Jaribu Chumbani Kwako"
    override fun tryInRoomAiSubtitle(title: String) = "Tazama '$title' inavyoonekana chumbani kabla ya kununua"
    override val catalogTitle = "Katalogi ya Bidhaa"
    override val catalogEmptyTitle = "Hakuna Bidhaa Katika Katalogi"
    override val catalogEmptySubtitle = "Duka hili halijaweka bidhaa zozote kwa sasa."
    override val viewShopCatalogBtn = "Angalia Duka & Katalogi"
    override val directionsAndMapBtn = "Ramani & Maelekezo"
    override val mapUnavailableLabel = "Ramani Haipatikani"
    override val chatWithFundiInApp = "Ongea na Fundi Ndani ya App"
    override val chatWithOwnerInApp = "Ongea na Mmiliki Ndani ya App"
    override val fundiBadgeTitle = "FUNDI & HUDUMA ZA ROOMIFY"
    override val shopBadgeTitle = "DUKA LA ROOMIFY MARKET"
    override val contactInformationTitle = "Mawasiliano & Taarifa"
    override val deliveryAvailableShort = "Usafiri Upo"
    override val storePickupShort = "Chukua Dukani"

    // Shops & Craftsmen
    override val shopsHeadingTitle = "Maduka ya Samani & Vitu vya Ndani"
    override val mafundiHeadingTitle = "Mafundi & Watoa Huduma"
    override val noShopsFoundTitle = "Hakuna Maduka Yaliyopatikana"
    override val noShopsFoundSubtitle = "Bado hakuna maduka yaliyosajiliwa yanayolingana na utafutaji wako."
    override val noFundisFoundMarketTitle = "Hakuna Mafundi Waliopatikana"
    override val noFundisFoundMarketSubtitle = "Bado hakuna mafundi waliosajiliwa chini ya vigezo hivi."
    override val completedWorkPortfolioTitle = "Kazi Alizofanya"
    override val completedWorkPortfolioSubtitle = "Picha za kazi zilizokamilishwa na fundi huyu"
    override val tradeFilterAll = "Zote"
    override val tradeFilterCarpenter = "Fundi Mbao"
    override val tradeFilterElectrician = "Fundi Umeme"
    override val tradeFilterPlumber = "Fundi Bomba"
    override val tradeFilterPainter = "Paka Rangi"
    override val tradeFilterDecor = "Mapambo"

    // AI Room Visualizer
    override val aiVisualizerTitle = "AI Panga Chumba"
    override val aiVisualizerSubtitle = "Tazama mpangilio wa samani kwenye chumba chako kabla ya kununua au kutoa oda."
    override val uploadRoomPhotoCta = "Pakia Picha ya Chumba"
    override val aiTemplatesTitle = "Mifano ya Kabla & Baada"
    override val aiTemplatesSubtitle = "Bonyeza mfano wowote kulinganisha au kuutumia kama kiolezo"
    override val aiBeforeLabel = "Kabla"
    override val aiAfterLabel = "Baada"
    override val aiUseTemplateBtn = "Tumia Kama Kiolezo"
    override val aiTemplateSingleRoom = "Chumba Kimoja"
    override val aiTemplateSelfContained = "Self-Contained"
    override val aiTemplateLivingRoom = "Sebule"
    override val aiTemplateSingleRoomItems = "Kitanda 4x6 • Dawati • Pazia"
    override val aiTemplateSelfContainedItems = "Kitanda 5x6 • Kabati • Meza Ndogo • Stendi ya Gesi"
    override val aiTemplateLivingRoomItems = "Sofa • Meza ya Kati • Zulia • Stendi ya TV"

    // Market Map Labels
    override val marketMapLegendShopsItems = "Maduka & Bidhaa"
    override val marketMapLegendSponsored = "Imedhaminiwa"
    override val marketMapLegendVerified = "Imethibitishwa"
    override val marketMapSatelliteLabel = "Setilaiti"
    override val marketMapViewLabel = "Ramani"
    override val marketMapOpenBtn = "Fungua"
    override val marketMapInquireLabel = "Uliza Bei"
    override val marketMapSearchPlaceholder = "Tafuta maduka, bidhaa, mafundi au eneo..."
    override val marketMapKindShop = "Duka"
    override val marketMapKindItem = "Bidhaa"
    override val marketMapKindFundi = "Fundi"

    // Supply Onboarding Modal & Listings Management
    override val onboardingModalTitle = "Uza au Jiunge na Roomify Market"
    override val onboardingModalSubtitle = "Chagua namna unavyotaka kutangaza bidhaa au huduma zako"
    override val onboardingMovingOutTitle = "Uza Vitu vya Kuhama"
    override val onboardingMovingOutSubtitle = "Uza samani zilizotumika moja kwa moja bila kuwa na duka"
    override val onboardingShopTitle = "Fungua Duka la Samani"
    override val onboardingShopSubtitle = "Tengeneza ukurasa wa duka, katalogi na alama kwenye ramani"
    override val onboardingFundiTitle = "Jisajili kama Fundi"
    override val onboardingFundiSubtitle = "Onyesha kazi zako, pokea oda maalum na onekana kwenye ramani"
    override val myListingsEmptyTitle = "Hujaweka bidhaa yoyote bado."
    override val postFirstListingBtn = "+ Weka Bidhaa Yako ya Kwanza"
    override val myListingsHeading = "Bidhaa Zangu Zilizochapishwa"
    override val boostListingTitle = "Pandisha Tangazo"
    override val boostListingSubtitle = "Weka tangazo lako juu kwenye Muhtasari na Ramani ya Maduka."
    override val boostConfirmBtn = "Washa Tangazo"
    override val boostPaymentRefLabel = "Kumbukumbu ya Malipo ya Simu"
    override val editListingTitle = "Hariri Bidhaa"
    override val deleteListingTitle = "Futa Bidhaa?"
    override fun deleteListingConfirm(title: String) = "Una uhakika unataka kufuta '$title'?"
    override val saveLabel = "Hifadhi"
    override val sellerOnboardingTitle = "Kamilisha Wasifu wa Muuzaji"
    override val sellerOnboardingNameLabel = "Jina la Duka / Karakana"
    override val sellerOnboardingPhoneLabel = "Namba ya Simu"
    override val sellerOnboardingWhatsappLabel = "Namba ya WhatsApp"
    override val sellerOnboardingAreaLabel = "Eneo la Biashara"
    override val saveAndContinueLabel = "Hifadhi & Endelea"
    override val closeLabel = "Funga"

    // Cross-linking & Local Transport
    override val unfurnishedCalloutTitle = "Pamba Nyumba Yako"
    override fun unfurnishedCalloutSubtitle(mtaa: String) = "Tafuta samani, mafundi wa kuchongesha na vitu vya kuhama karibu na $mtaa"
    override val recommendedTransportTitle = "Utaratibu wa Usafiri"
    override val transportHintBajaji = "Inafaa kusafirishwa kwa Bajaji ya mizigo midogo"
    override val transportHintGuta = "Inafaa kusafirishwa kwa Guta la mizigo"
    override val transportHintKirikuu = "Inafaa kusafirishwa kwa Kirikuu / Pickup ya mizigo"

    // Post Furniture / Post Shop / Furniture Choice
    override val postFurnitureTitle = "Weka Samani au Bidhaa"
    override val postFurnitureSubtitle = "Wafikie wanunuzi wanaotafuta vyumba na samani karibu nawe"
    override val postFurnitureMovingOutTitle = "Weka Kitu cha Kuhama"
    override val postFurnitureSubmitBtn = "CHAPISHA BIDHAA"
    override val postFurnitureSubmittingBtn = "INACHAPISHA..."
    override val postFurnitureMtaaLabel = "Mtaa / Eneo"
    override val postFurnitureLeadTimeHint = "Muda wa Kutengeneza (mf. Siku 5–7)"
    override val postFurnitureMaterialHint = "Aina ya Mbao / Malighafi"
    override val postFurnitureWhatsappLabel = "Namba ya WhatsApp"
    override val postFurnitureSupplySectionTitle = "Aina ya Upatikanaji"
    override val postFurniturePricingSectionTitle = "Aina ya Bei"
    override val postFurnitureDeliverySectionTitle = "Usafiri & Uwasilishaji"
    override val postFurniturePaymentSectionTitle = "Usalama wa Malipo"
    override val postShopTitle = "Sajili Duka / Karakana"
    override val postShopSubmitBtn = "SAJILI DUKA"
    override val postShopSubmittingBtn = "INASAJILI..."
    override val postShopPortfolioLabel = "Picha za Kazi Zilizokamilika"
    override val postShopAddPortfolioBtn = "Ongeza Picha za Kazi"
    override val furnitureChoiceTopTitle = "Soko la Samani & Mapambo"
    override val furnitureChoiceHeading = "Unatafuta Samani au Mapambo?"
    override val furnitureChoiceSubheading = "Unataka kufanya nini leo?"
    override val furnitureChoiceBrowseTitle = "Angalia samani na vitu vya ndani"
    override val furnitureChoiceBrowseSubtitle = "Gundua bidhaa tayari dukani, mafundi na vitu vya kuhama"
    override val furnitureChoicePostTitle = "Uza bidhaa au simamia duka langu"
    override val furnitureChoicePostSubtitle = "Weka samani, oda maalum au katalogi ya duka lako"

    // Rooms-to-Furniture Cross-Link
    override val furnishRoomCalloutTitle = "Pamba Chumba Hiki"
    override fun furnishRoomCalloutSubtitle(mtaa: String) = "Angalia vitanda, madawati na mahitaji karibu na $mtaa"
    override val furnishRoomCalloutCta = "Fungua Soko"

    override fun formatWhatsAppProductInquiry(
        ownerName: String,
        title: String,
        price: String,
        area: String,
        reference: String
    ): String = "Habari $ownerName, nimeona '$title' kwenye Roomify Market ($price, $area). Kumb: $reference. Je, bado ipo?"

    override fun formatWhatsAppShopInquiry(
        name: String,
        area: String,
        isFundi: Boolean,
        reference: String
    ): String = if (isFundi) {
        "Habari $name, nimeona wasifu wako wa kazi hapa $area kupitia Roomify Market. Kumb: $reference. Naomba kuzungumzia kazi."
    } else {
        "Habari $name, nimeona duka lako hapa $area kupitia Roomify Market. Kumb: $reference. Naomba orodha ya bidhaa zilizopo."
    }

    // Seller Portal Strings
    override val sellerOverview = "Muhtasari"
    override val sellerOrders = "Oda za Wateja"
    override val sellerMyProducts = "Bidhaa Zangu"
    override val sellerMyShop = "Duka Langu"
    override val sellerPortalTitle = "Portal ya Muuzaji"

    override val setUpShop = "Fungua Duka"
    override val shareShopWhatsApp = "Shiriki Duka WhatsApp"
    override val pendingVerification = "Kuthibitishwa"
    override val verifiedShopBadge = "Duka Lililothibitishwa"
    override val onboardingTitle = "Hatua 3 za Kukamilisha Duka"
    override val onboardingStep1 = "Kamilisha Taarifa na Ramani ya Duka"
    override val onboardingStep2 = "Weka Namba ya Kupokea Malipo"
    override val onboardingStep3 = "Posti Bidhaa Yako ya Kwanza"

    override val totalSales = "Jumla ya Mauzo"
    override val activeOrders = "Oda Zinazoendelea"
    override val customerReach = "Wateja Waliokutafuta"
    override val customerReachSub = "Mitazamo, WhatsApp & Simu"
    override val postFirstProductCta = "+ Posti Bidhaa ya Kwanza"

    override val sameAsPhone = "Sawa na Namba ya Simu"
    override val emailOptional = "Barua Pepe (Si Lazima)"
    override val deliveryTermsLabel = "Utaratibu wa Usafiri"
    override val deliveryOptionFreeDar = "Usafiri Bure Dar"
    override val deliveryOptionBuyerPays = "Mnunuzi Analipia Usafiri"
    override val deliveryOptionUpcountry = "Tunasafirisha Mikoani"
    override val openingHoursLabel = "Muda wa Kazi"
    override val openingHoursPlaceholder = "Jumatatu–Jumamosi, 8:00 Asubuhi – 1:00 Jioni"
    override val payoutSectionTitle = "Akaunti ya Kupokea Malipo"
    override val payoutPhoneLabel = "Namba ya Kupokea Malipo / Lipa Namba"
    override val payoutNameLabel = "Jina la Akaunti"
    override val tinNumberLabel = "Namba ya TIN / Leseni ya Biashara (Si Lazima)"
    override val shopPhotosLabel = "Picha za Duka"

    override val noProductsListedYet = "Hujaposti bidhaa bado"
    override val noProductsListedSubtitle = "Anza kuposti samani na vitu vya nyumbani ili kuwafikia wateja Roomify Market."
    override val postProductCta = "+ Posti Bidhaa"
    override val filterAll = "Zote"
    override val filterAvailable = "Zilizopo"
    override val filterSold = "Zilizouzwa"
    override val filterBoosted = "Zilizokuzwa"

    override val totalEarned = "Mapato Yote"
    override val pendingPayout = "Malipo Yanayosubiri"
    override val ordersAll = "Zote"
    override val ordersPending = "Mpya"
    override val ordersPreparing = "Zinaandaliwa"
    override val ordersCompleted = "Zimekamilika"
    override val paidBadge = "Imelipiwa"
    override val pendingPaymentBadge = "Inasubiri Malipo"
    override val whatsAppBuyer = "WhatsApp Mteja"
    override val callBuyer = "Piga Simu Mteja"
    override val startPreparing = "Anza Kuandaa"
    override val outForDelivery = "Inasafirishwa"
    override val markDelivered = "Weka Imewasilishwa"
    override val deliveredBadge = "Imewasilishwa"
    override val noOrdersYetTitle = "Bado huna oda"
    override val noOrdersYetSubtitle = "Shiriki kiungo cha duka lako na wateja kwenye WhatsApp ili kuanza kupokea oda."
}
