package com.example.engine

import com.example.model.AbilityCategory
import com.example.model.CharacterAbility
import com.example.model.CharacterBehaviourProfile
import com.example.model.EnemyBehaviorState
import com.example.model.Entity
import com.example.model.EntityGrade
import com.example.model.IntelligenceLevel
import com.example.model.PowerTag

object CharacterBehaviourDatabase {

  fun profileFor(entity: Entity): CharacterBehaviourProfile {
    return customProfiles[entity.id]?.invoke(entity) ?: buildDerivedProfile(entity)
  }

  private val customProfiles: Map<String, (Entity) -> CharacterBehaviourProfile> = mapOf(
    "E-023" to { e ->
      CharacterBehaviourProfile(
        entityId = e.id,
        intelligenceLevel = IntelligenceLevel.ANIMAL_INSTINCT,
        canSpeak = false,
        personality = "Primal, relentless apex predator driven purely by combat instinct; non-verbal.",
        aggressionLevel = 10,
        preferredBehavior = "Locks onto the strongest active energy signature and closes distance relentlessly.",
        movementBehavior = "Predatory low-stance bounding charges; tracks kinetic and power flashes rather than tactical routes.",
        abilityUsageStyle = "Instinctive melee mauling paired with involuntary Power Theft and physical adaptation upon taking hits.",
        defensiveBehavior = "Ignores diplomacy; hardens physiology reactively after sustaining repeated attacks.",
        threatResponse = "Does not retreat or analyze; escalates physical ferocity whenever struck or outpaced.",
        environmentalAdaptation = "Body adapts reflexively to hostile hazards rather than manipulating terrain strategically.",
        specialBehavior = "Power Theft & Mahoraga-Like Adaptation: absorbs active combat powers and grows resistant to repeated attack categories.",
        weaknessExploitation = "Lacks strategic planning, speech, and tech comprehension—vulnerable to indirect tech traps and varied non-repeating tactics.",
        retreatOrNegotiation = "Never negotiates or speaks; cannot perform knowledge-based retreat plans.",
        availableStates = setOf(
          EnemyBehaviorState.IDLE,
          EnemyBehaviorState.ALERT,
          EnemyBehaviorState.PURSUING,
          EnemyBehaviorState.ATTACKING,
          EnemyBehaviorState.ADAPTING,
          EnemyBehaviorState.SPECIAL_ABILITY,
          EnemyBehaviorState.DEFEATED,
        ),
        abilities = listOf(
          CharacterAbility(
            id = "oculus_instinct_strike",
            name = "Instinctive Pursuit Rush",
            description = "Non-verbal feral lunge driven by pure predatory momentum.",
            effectSummary = "Deals heavy kinetic damage and pressures the Saviour's stance.",
            category = AbilityCategory.NORMAL_ATTACK,
            rangeOrArea = "Close melee rush",
            cooldownTurns = 0,
            conditionSummary = "Always available while pursuing.",
            limitations = "Predictable straight-line pursuit without tactical feints.",
            environmentalInteraction = "Smashes blindly through fragile cover.",
            counterplayHint = "Use traps, terrain law, or automated tech rather than raw frontal brawls.",
            visualEffect = "Crimson predatory blur & kinetic claw impact",
            audioEffect = "Guttural beast snarl & ground shock",
            baseDamage = 11,
            baseThreatShift = 6,
            stabilityImpact = -3,
          ),
          CharacterAbility(
            id = "oculus_power_theft",
            name = "Power Theft",
            description = "Instinctively siphons an active power from an encountered fighter (established canon).",
            effectSummary = "Copies the Saviour's primary power into Oculus's stolen repertoire and spikes Boss Threat.",
            category = AbilityCategory.SIGNATURE,
            rangeOrArea = "Direct contact / aura siphon",
            cooldownTurns = 3,
            conditionSummary = "Triggers once the Saviour engages with signature abilities.",
            limitations = "Cannot parse complex constructed technology devices.",
            environmentalInteraction = "Surges aggressively during high-energy clashes.",
            counterplayHint = "Switch between indirect realm laws, stealth, and tech gadgets instead of repeating one power.",
            visualEffect = "Dark crimson siphon tether draining cyan sparks",
            audioEffect = "Resonant vacuum hum & beast roar",
            baseDamage = 13,
            baseThreatShift = 10,
            stabilityImpact = -5,
            appliesEnvFlag = "POWER_STOLEN",
          ),
          CharacterAbility(
            id = "oculus_adaptation",
            name = "Mahoraga-Like Adaptation",
            description = "Physiology mutates reflexively after absorbing repeated hits of the same style.",
            effectSummary = "Adapts against the player's last combat category and raises defensive armor.",
            category = AbilityCategory.DEFENSIVE,
            rangeOrArea = "Self-mutation",
            cooldownTurns = 2,
            conditionSummary = "Activates when Boss Threat rises or an attack style repeats.",
            limitations = "Biological reaction only—zero strategic foresight.",
            environmentalInteraction = "Develops temporary resistance to hostile realm hazards.",
            counterplayHint = "Rotate between Stealth, Realm Law, and Saviour Powers every turn.",
            visualEffect = "Spinning obsidian-gold adaptation wheel over Oculus",
            audioEffect = "Metallic bone-lock click & low growl",
            baseDamage = 4,
            baseThreatShift = 5,
            shieldGain = 18,
            stabilityImpact = 0,
          ),
          CharacterAbility(
            id = "oculus_primal_crush",
            name = "Apex Strength Overrun",
            description = "Unleashes extreme physical strength to shatter shields and terrain.",
            effectSummary = "Heavy shield-crushing strike with high Integrity impact.",
            category = AbilityCategory.SPECIAL_ATTACK,
            rangeOrArea = "Close shockwave",
            cooldownTurns = 2,
            conditionSummary = "Used during aggressive phases.",
            limitations = "Leaves opening for agile or ranged counters afterward.",
            environmentalInteraction = "Craters the immediate battle zone.",
            counterplayHint = "Keep shields up or trigger environmental traps during recovery.",
            visualEffect = "Massive crimson shockwave ring",
            audioEffect = "Deafening impact boom",
            baseDamage = 15,
            baseThreatShift = 8,
            stabilityImpact = -7,
          ),
        ),
      )
    },

    "E-026" to { e ->
      CharacterBehaviourProfile(
        entityId = e.id,
        intelligenceLevel = IntelligenceLevel.SUPERNATURAL_MASTERMIND,
        canSpeak = true,
        personality = "Calculating, composed technological mastermind who treats every duel as a solvable tactical system.",
        aggressionLevel = 7,
        preferredBehavior = "Analyzes the Saviour's loadout, deploys clones as decoys, and repositions via teleportation.",
        movementBehavior = "Instant tactical teleportation to high-ground flanks or blind angles.",
        abilityUsageStyle = "Combines spatial displacement with technological suppression, Self-Cloning, and Oculus Cloning.",
        defensiveBehavior = "Teleports out of lethal trajectories while leaving holographic/clone decoys behind.",
        threatResponse = "Immediately reassesses the battlefield and alters tactics whenever a plan fails.",
        environmentalAdaptation = "Hijacks tech/code laws and calibrates sensor arrays for any realm.",
        specialBehavior = "Battlefield Re-Planning + Oculus Cloning: deploys autonomous Oculus clones alongside personal tech rigs.",
        weaknessExploitation = "Exploits predictable routines and non-tech brute charges; struggles only if reality laws erase tech telemetry.",
        retreatOrNegotiation = "Will tactically withdraw via teleport or offer cold strategic terms if odds collapse.",
        availableStates = setOf(
          EnemyBehaviorState.INVESTIGATING,
          EnemyBehaviorState.ALERT,
          EnemyBehaviorState.ATTACKING,
          EnemyBehaviorState.DEFENDING,
          EnemyBehaviorState.ADAPTING,
          EnemyBehaviorState.RETREATING,
          EnemyBehaviorState.NEGOTIATING,
          EnemyBehaviorState.SPECIAL_ABILITY,
          EnemyBehaviorState.DEFEATED,
        ),
        abilities = listOf(
          CharacterAbility(
            id = "kyro_tech_barrage",
            name = "Advanced Tech Telemetry Strike",
            description = "Locks onto the Saviour's last tactical pattern with precision technological drones.",
            effectSummary = "Deals calculated damage while scanning and countering repeated tactics.",
            category = AbilityCategory.NORMAL_ATTACK,
            rangeOrArea = "Long-range precision lock",
            cooldownTurns = 0,
            conditionSummary = "Available at any phase.",
            limitations = "Accuracy drops slightly if Realm Law scrambles digital signals.",
            environmentalInteraction = "Amplified in High-Tech & Simulation realms.",
            counterplayHint = "Use Realm Law interference or stealth to break drone lock-on.",
            visualEffect = "Cyan-crimson laser grid & drone volley",
            audioEffect = "High-tech lock tone & pulse discharge",
            baseDamage = 9,
            baseThreatShift = 5,
            stabilityImpact = -3,
          ),
          CharacterAbility(
            id = "kyro_teleport_replan",
            name = "Spatial Teleport & Battlefield Replan",
            description = "Warps across the arena to negate incoming pressure and rewrite his engagement plan.",
            effectSummary = "Grants tactical shielding, adapts against the player's last strategy, and shifts threat.",
            category = AbilityCategory.DEFENSIVE,
            rangeOrArea = "Arena-wide blink",
            cooldownTurns = 2,
            conditionSummary = "Triggered when threatened or repeating patterns are detected.",
            limitations = "Disrupted by spatial-sealing abilities or Temporal Anchors.",
            environmentalInteraction = "Avoids ground hazards instantly.",
            counterplayHint = "Anchor space/time laws before committing heavy attacks.",
            visualEffect = "Hexagonal phase-blink & holographic wireframe",
            audioEffect = "Crisp spatial snap & data chime",
            baseDamage = 5,
            baseThreatShift = 4,
            shieldGain = 16,
            stabilityImpact = -2,
          ),
          CharacterAbility(
            id = "kyro_self_cloning",
            name = "Autonomous Self-Cloning Matrix",
            description = "Generates synchronized combat clones of Kyro to surround the Saviour.",
            effectSummary = "Creates decoy interference (`CLONE_DECOY_ACTIVE`), splitting Saviour focus and raising threat.",
            category = AbilityCategory.SPECIAL_ATTACK,
            rangeOrArea = "Multi-angle flank",
            cooldownTurns = 3,
            conditionSummary = "Phase 2+ tactical escalation.",
            limitations = "Clones collapse if the real Kyro's frequency is isolated.",
            environmentalInteraction = "Synchronizes across reflective or digital terrain.",
            counterplayHint = "Use area sweeps or perception/recon skills to pinpoint the true Kyro.",
            visualEffect = "Three shimmering crimson-tech silhouettes",
            audioEffect = "Harmonic synth split",
            baseDamage = 10,
            baseThreatShift = 9,
            shieldGain = 8,
            stabilityImpact = -4,
            appliesEnvFlag = "CLONE_DECOY_ACTIVE",
          ),
          CharacterAbility(
            id = "kyro_oculus_cloning",
            name = "Oculus Cloning Protocol",
            description = "Deploys an engineered Oculus clone directly into battle (established canon).",
            effectSummary = "Unleashes a feral clone assault that batters Integrity and destabilizes the battlefield.",
            category = AbilityCategory.SIGNATURE,
            rangeOrArea = "Field-wide deployment",
            cooldownTurns = 4,
            conditionSummary = "Phase 3+ or high-stakes escalation.",
            limitations = "Requires active tech telemetry; high cooldown.",
            environmentalInteraction = "Overwhelms fragile arenas.",
            counterplayHint = "Target Kyro's control node or seal the rift before the clone finishes charging.",
            visualEffect = "Containment pod rupture & dark crimson beast surge",
            audioEffect = "Alarm klaxon + mechanical beast roar",
            baseDamage = 15,
            baseThreatShift = 11,
            stabilityImpact = -7,
            appliesEnvFlag = "CLONE_DECOY_ACTIVE",
          ),
        ),
      )
    },

    "E-027" to { e ->
      CharacterBehaviourProfile(
        entityId = e.id,
        intelligenceLevel = IntelligenceLevel.TACTICAL_WARRIOR,
        canSpeak = true,
        personality = "Disciplined, fierce Rank 1 DarkHeroes warrior; proud of hand-to-hand mastery and chakra discipline.",
        aggressionLevel = 8,
        preferredBehavior = "Closes distance via dimensional step and dominates close quarters with martial combos and chakra constructs.",
        movementBehavior = "Instant dimensional traversal ('can travel anywhere') to close gaps or bypass barriers.",
        abilityUsageStyle = "Chains rapid martial strikes into devastating chakra punches and the Gigantic Chakra Hand.",
        defensiveBehavior = "Uses agile martial parries and dimensional sidesteps.",
        threatResponse = "Respects worthy opponents; escalates cleanly from martial testing to full chakra supremacy.",
        environmentalAdaptation = "Crosses any dimensional obstacle using spatial travel.",
        specialBehavior = "Rank 1 DarkHeroes Authority: commands immense chakra force without relying on Oculus's power theft.",
        weaknessExploitation = "Prefers honorable close combat; vulnerable if lured into strict Realm Law traps.",
        retreatOrNegotiation = "Will acknowledge strong warriors or withdraw dimensionally if mission parameters end.",
        availableStates = setOf(
          EnemyBehaviorState.ALERT,
          EnemyBehaviorState.PURSUING,
          EnemyBehaviorState.ATTACKING,
          EnemyBehaviorState.DEFENDING,
          EnemyBehaviorState.RETREATING,
          EnemyBehaviorState.SPECIAL_ABILITY,
          EnemyBehaviorState.DEFEATED,
        ),
        abilities = listOf(
          CharacterAbility(
            id = "clover_martial_combo",
            name = "Rank 1 Hand-to-Hand Combo",
            description = "Lightning-fast martial arts barrage honed as Rank 1 of DarkHeroes.",
            effectSummary = "Strikes repeatedly in melee for crisp Integrity damage.",
            category = AbilityCategory.NORMAL_ATTACK,
            rangeOrArea = "Close martial range",
            cooldownTurns = 0,
            conditionSummary = "Always available.",
            limitations = "Needs proximity (bridged via Dimensional Travel).",
            environmentalInteraction = "Shatters nearby stone and pillars.",
            counterplayHint = "Maintain distance barriers or counter-timing.",
            visualEffect = "Golden-crimson martial afterimages",
            audioEffect = "Rapid supersonic punch snaps",
            baseDamage = 10,
            baseThreatShift = 5,
            stabilityImpact = -2,
          ),
          CharacterAbility(
            id = "clover_dim_travel",
            name = "Dimensional Step Flank",
            description = "Travels anywhere through dimensional seams to bypass defenses.",
            effectSummary = "Negates cover, boosts evasion shield, and sets up a heavy strike.",
            category = AbilityCategory.ENVIRONMENTAL,
            rangeOrArea = "Unlimited dimensional reach",
            cooldownTurns = 2,
            conditionSummary = "Used whenever distanced or walled off.",
            limitations = "Rift anchors slow re-entry.",
            environmentalInteraction = "Can slip across colliding Incursion maps effortlessly.",
            counterplayHint = "Anchor local laws before Clover exits the seam.",
            visualEffect = "Crisp dimensional tear & sudden reappearance",
            audioEffect = "Sharp air implosion",
            baseDamage = 6,
            baseThreatShift = 6,
            shieldGain = 12,
            stabilityImpact = -5,
          ),
          CharacterAbility(
            id = "clover_chakra_punches",
            name = "Devastating Chakra Punches",
            description = "Channels concentrated chakra into reality-shaking fists.",
            effectSummary = "High-impact strike that shakes dimensional stability.",
            category = AbilityCategory.SPECIAL_ATTACK,
            rangeOrArea = "Shockwave cone",
            cooldownTurns = 2,
            conditionSummary = "Phase 2+ combat pressure.",
            limitations = "High energy flare alerts defenders a beat beforehand.",
            environmentalInteraction = "Cracks terrain across the arena.",
            counterplayHint = "Deflect with Saviour barriers or law counters.",
            visualEffect = "Blazing crimson-violet chakra fist bursts",
            audioEffect = "Thunderous concussive crack",
            baseDamage = 13,
            baseThreatShift = 8,
            stabilityImpact = -6,
          ),
          CharacterAbility(
            id = "clover_gigantic_chakra_hand",
            name = "Gigantic Chakra Hand",
            description = "Summons a colossal chakra hand to crush or seize the battlefield.",
            effectSummary = "Massive signature assault dealing severe Integrity & Stability impact.",
            category = AbilityCategory.SIGNATURE,
            rangeOrArea = "Full arena zone",
            cooldownTurns = 3,
            conditionSummary = "Climax / Phase 3+ signature move.",
            limitations = "Telegraphed summoning buildup.",
            environmentalInteraction = "Reshapes local ground geometry.",
            counterplayHint = "Evade with speed/stealth or redirect the hand via Realm Law.",
            visualEffect = "Towering translucent crimson-gold chakra colossus hand",
            audioEffect = "Deep earth-shaking bass roar",
            baseDamage = 16,
            baseThreatShift = 10,
            stabilityImpact = -9,
          ),
        ),
      )
    },

    "E-001" to { e ->
      CharacterBehaviourProfile(
        entityId = e.id,
        intelligenceLevel = IntelligenceLevel.CUNNING_PREDATOR,
        canSpeak = false,
        personality = "Eerie, patient folklore stalker; communicates only through deceptive whistling.",
        aggressionLevel = 7,
        preferredBehavior = "Creates acoustic uncertainty—when the whistle sounds close, he is far; when faint, he is right behind you.",
        movementBehavior = "Silent long-stride stalking guided by sound echoes and footprints.",
        abilityUsageStyle = "Applies whistle misdirection first (`WHISTLE_UNCERTAINTY`), then strikes from blind angles.",
        defensiveBehavior = "Vanishes back into mist/darkness when pinned down.",
        threatResponse = "Hunts relentlessly across terrain; intensifies fear aura as Stability drops.",
        environmentalAdaptation = "Thrives in foggy forests, silent streets, and resonant corridors.",
        specialBehavior = "Inverted Distance Whistle: acoustic deception scrambles normal danger gauges.",
        weaknessExploitation = "Silent/sound-nullifying zones and protective ward barriers blunt his tracking.",
        retreatOrNegotiation = "Never negotiates; fades into mist if outmaneuvered.",
        availableStates = setOf(
          EnemyBehaviorState.IDLE,
          EnemyBehaviorState.INVESTIGATING,
          EnemyBehaviorState.PURSUING,
          EnemyBehaviorState.ATTACKING,
          EnemyBehaviorState.RETREATING,
          EnemyBehaviorState.SPECIAL_ABILITY,
          EnemyBehaviorState.DEFEATED,
        ),
        abilities = listOf(
          CharacterAbility(
            id = "silbon_whistle",
            name = "Distant Whistling Deception",
            description = "Emits an inverted whistle—faint means perilously close, loud means distant.",
            effectSummary = "Inflicts `WHISTLE_UNCERTAINTY`, draining Stability and masking his true position.",
            category = AbilityCategory.ENVIRONMENTAL,
            rangeOrArea = "Arena-wide acoustic radius",
            cooldownTurns = 2,
            conditionSummary = "Opening & ambush phases.",
            limitations = "Neutralized in silence/null-sound fields.",
            environmentalInteraction = "Echoes stronger in forests, ruins, and sound dimensions.",
            counterplayHint = "Use Stealth/Recon or Silence anchors to read true distance instead of sound.",
            visualEffect = "Rippling crimson soundwave rings from off-screen",
            audioEffect = "Hollow descending folklore whistle",
            baseDamage = 5,
            baseThreatShift = 8,
            stabilityImpact = -7,
            appliesEnvFlag = "WHISTLE_UNCERTAINTY",
          ),
          CharacterAbility(
            id = "silbon_tracking",
            name = "Spectral Stalker Strike",
            description = "Closes in silently after whistling to ambush exposed targets.",
            effectSummary = "Deals extra damage if `WHISTLE_UNCERTAINTY` is active.",
            category = AbilityCategory.SPECIAL_ATTACK,
            rangeOrArea = "Blindside melee",
            cooldownTurns = 1,
            conditionSummary = "Amplified when Whistle Uncertainty is active.",
            limitations = "Blunted by defensive barriers.",
            environmentalInteraction = "Follows trail marks across darkness.",
            counterplayHint = "Clear Whistle Uncertainty with Recon before attacking.",
            visualEffect = "Tall shadow silhouette lunging from edge",
            audioEffect = "Sudden bone-sack rattle",
            baseDamage = 12,
            baseThreatShift = 6,
            stabilityImpact = -4,
          ),
          CharacterAbility(
            id = "silbon_fear_aura",
            name = "Chilling Fear Presence",
            description = "Projects lingering dread that erodes party composure.",
            effectSummary = "Reduces Stability and forces defensive caution.",
            category = AbilityCategory.NORMAL_ATTACK,
            rangeOrArea = "Proximity aura",
            cooldownTurns = 0,
            conditionSummary = "Always available.",
            limitations = "Weak against high Saviour Bond.",
            environmentalInteraction = "Stronger in Horror realms.",
            counterplayHint = "Raise Saviour Bond or activate protective barriers.",
            visualEffect = "Cold violet-crimson mist creep",
            audioEffect = "Low chilling wind",
            baseDamage = 7,
            baseThreatShift = 5,
            stabilityImpact = -5,
          ),
        ),
      )
    },

    "E-002" to { e ->
      CharacterBehaviourProfile(
        entityId = e.id,
        intelligenceLevel = IntelligenceLevel.CUNNING_PREDATOR,
        canSpeak = true,
        personality = "Mischievous yet dangerous aquatic yokai; bold in water, cautious and tricky on dry land.",
        aggressionLevel = 6,
        preferredBehavior = "Drags foes toward water currents; if stranded away from water, protects its head-dish.",
        movementBehavior = "Darting underwater ambush strokes; hunched, defensive hops away from water.",
        abilityUsageStyle = "Relies heavily on Water Manipulation & Grappling in aquatic maps; plays defensive/evasive elsewhere.",
        defensiveBehavior = "Protects its water-filled head bowl; retreats if dehydrated.",
        threatResponse = "Turns aggressively dominant in aquatic arenas, cautious when dry.",
        environmentalAdaptation = "Dramatically stronger in aquatic dimensions; significantly weakened away from water.",
        specialBehavior = "Aquatic Dependency: behaviour shifts cleanly between water dominance and dry-land caution.",
        weaknessExploitation = "Away from water, spilling/evaporating its head dish breaks its strength.",
        retreatOrNegotiation = "May bow or bargain mischievously if defeated politely or deprived of water.",
        availableStates = setOf(
          EnemyBehaviorState.IDLE,
          EnemyBehaviorState.ALERT,
          EnemyBehaviorState.PURSUING,
          EnemyBehaviorState.ATTACKING,
          EnemyBehaviorState.DEFENDING,
          EnemyBehaviorState.RETREATING,
          EnemyBehaviorState.NEGOTIATING,
          EnemyBehaviorState.DEFEATED,
        ),
        abilities = listOf(
          CharacterAbility(
            id = "kappa_water_surge",
            name = "Tidal Surge Manipulation",
            description = "Whips currents into crushing aquatic waves.",
            effectSummary = "Strong in aquatic realms (`WATER_SURGE`); drastically weaker on dry maps.",
            category = AbilityCategory.ENVIRONMENTAL,
            rangeOrArea = "Channelled water zone",
            cooldownTurns = 2,
            conditionSummary = "Full potency in Aquatic environments.",
            limitations = "Significantly weakened away from water.",
            environmentalInteraction = "Floods low terrain (`WATER_SURGE`).",
            counterplayHint = "Pull the fight away from water or evaporate/freeze currents.",
            visualEffect = "Swirling teal-crimson torrent wave",
            audioEffect = "Rushing river crash",
            baseDamage = 12,
            baseThreatShift = 7,
            stabilityImpact = -5,
            appliesEnvFlag = "WATER_SURGE",
            requiresEnv = "WATER",
          ),
          CharacterAbility(
            id = "kappa_grapple",
            name = "Yokai River Grapple",
            description = "Exceptional grappling grip attempting to drag the Saviour under.",
            effectSummary = "High melee grip damage; stronger when `WATER_SURGE` is active.",
            category = AbilityCategory.NORMAL_ATTACK,
            rangeOrArea = "Close grapple",
            cooldownTurns = 0,
            conditionSummary = "Always available.",
            limitations = "Vulnerable if forced into bowing/tilting its head.",
            environmentalInteraction = "Pulls targets into deep channels.",
            counterplayHint = "Use agility, Realm Law, or bow-trick counterplay.",
            visualEffect = "Webbed strike grip & splash ring",
            audioEffect = "Heavy splash & yokai cackle",
            baseDamage = 8,
            baseThreatShift = 5,
            stabilityImpact = -3,
          ),
          CharacterAbility(
            id = "kappa_shell_guard",
            name = "Carapace & Bowl Guard",
            description = "Tucks behind its hardened shell when pressured away from water.",
            effectSummary = "Gains defensive shielding while conserving head-bowl moisture.",
            category = AbilityCategory.DEFENSIVE,
            rangeOrArea = "Self",
            cooldownTurns = 2,
            conditionSummary = "Prioritized on non-aquatic realms or when threatened.",
            limitations = "Leaves offense low during guard.",
            environmentalInteraction = "Defensive stance away from rivers.",
            counterplayHint = "Strike with shockwaves or realm law shifts to tilt its head bowl.",
            visualEffect = "Emerald-amber shell guard flash",
            audioEffect = "Hollow carapace thud",
            baseDamage = 3,
            baseThreatShift = 2,
            shieldGain = 15,
            stabilityImpact = 0,
          ),
        ),
      )
    },

    "E-006" to { e ->
      CharacterBehaviourProfile(
        entityId = e.id,
        intelligenceLevel = IntelligenceLevel.SUPERNATURAL_MASTERMIND,
        canSpeak = true,
        personality = "Sadistic, theatrical nightmare weaver who mocks opponents and warps rules inside dreams.",
        aggressionLevel = 8,
        preferredBehavior = "Pulls encounters into dream-warped terrain (`DREAM_SHIFT`) and preys on psychological illusions.",
        movementBehavior = "Appears inside reflections, corridors, and dream transitions instantaneously.",
        abilityUsageStyle = "Alternates Dream-World Transformation with disorienting illusions and claw ambushes.",
        defensiveBehavior = "Dissolves illusionary bodies whenever struck inside a dream.",
        threatResponse = "Grows mockingly bolder when Fear/Dream hazards stick; loses grip outside dream domains.",
        environmentalAdaptation = "Overwhelming inside Dream/Memory realms; severely constrained in waking physical realms.",
        specialBehavior = "Dream Realm Dependency: full reality warping in dream realms, limited waking-world manifestation.",
        weaknessExploitation = "Lucid focus, grounding laws, or dragging him out of the Dream Realm strips his invulnerability.",
        retreatOrNegotiation = "Taunts rather than negotiates; retreats into slumber seams if pulled into waking reality.",
        availableStates = setOf(
          EnemyBehaviorState.ALERT,
          EnemyBehaviorState.ATTACKING,
          EnemyBehaviorState.DEFENDING,
          EnemyBehaviorState.ADAPTING,
          EnemyBehaviorState.RETREATING,
          EnemyBehaviorState.SPECIAL_ABILITY,
          EnemyBehaviorState.DEFEATED,
        ),
        abilities = listOf(
          CharacterAbility(
            id = "freddy_dream_shift",
            name = "Dream-World Transformation",
            description = "Rewrites the arena into a surreal nightmare corridor.",
            effectSummary = "Applies `DREAM_SHIFT`, amplifying illusions and eroding Reality Stability.",
            category = AbilityCategory.ENVIRONMENTAL,
            rangeOrArea = "Full battleground",
            cooldownTurns = 3,
            conditionSummary = "Peak power in Dream/Memory realms; strained in waking realms.",
            limitations = "Limited influence outside dream realms.",
            environmentalInteraction = "Fuses terrain into nightmare architecture.",
            counterplayHint = "Anchor waking Realm Laws or Lucid Resolve to shatter `DREAM_SHIFT`.",
            visualEffect = "Warping crimson-green nightmare boiler haze",
            audioEffect = "Scraping metal claws & echoed lullaby",
            baseDamage = 8,
            baseThreatShift = 8,
            stabilityImpact = -8,
            appliesEnvFlag = "DREAM_SHIFT",
            requiresEnv = "DREAM",
          ),
          CharacterAbility(
            id = "freddy_nightmare_illusion",
            name = "Hallucinatory Nightmare Trap",
            description = "Creates twisting illusions to bait fatal missteps.",
            effectSummary = "Deals psychological Integrity damage and boosts Boss Shield via decoys.",
            category = AbilityCategory.SPECIAL_ATTACK,
            rangeOrArea = "Mindscape radius",
            cooldownTurns = 2,
            conditionSummary = "Boosted while `DREAM_SHIFT` is active.",
            limitations = "Pierced by truth/temporal perception or calm resolve.",
            environmentalInteraction = "Uses mirrors and shadows to multiply nightmares.",
            counterplayHint = "Clear illusions with Saviour perception or Realm Law anchoring.",
            visualEffect = "Flickering warped mirrors & razor shadows",
            audioEffect = "Mocking distorted laughter",
            baseDamage = 11,
            baseThreatShift = 6,
            shieldGain = 10,
            stabilityImpact = -5,
          ),
          CharacterAbility(
            id = "freddy_claw_slash",
            name = "Bladed Nightmare Swipe",
            description = "Direct ambush slash when the target hesitates.",
            effectSummary = "Standard physical strike; weaker in waking reality.",
            category = AbilityCategory.NORMAL_ATTACK,
            rangeOrArea = "Close swipe",
            cooldownTurns = 0,
            conditionSummary = "Always available.",
            limitations = "Reduced lethality outside dream space.",
            environmentalInteraction = "Sparks across metal surfaces.",
            counterplayHint = "Keep waking reality anchored.",
            visualEffect = "Four crimson slash arcs",
            audioEffect = "Metallic shriek",
            baseDamage = 8,
            baseThreatShift = 4,
            stabilityImpact = -2,
          ),
        ),
      )
    },

    "E-007" to { e ->
      CharacterBehaviourProfile(
        entityId = e.id,
        intelligenceLevel = IntelligenceLevel.COSMIC_ENIGMA,
        canSpeak = true,
        personality = "Theatrical, predatory cosmic terror feeding on dread and fractured confidence.",
        aggressionLevel = 8,
        preferredBehavior = "Shapeshifts into tailored fears and tests Saviour composure through unpredictable illusions.",
        movementBehavior = "Unnatural appearing/vanishing from drains, shadows, and shapeshifted forms.",
        abilityUsageStyle = "Combines Fear Manipulation with Shapeshifting strikes and Unnatural Regeneration.",
        defensiveBehavior = "Regenerates through terror; falters when courage (`FEAR_BROKEN`) takes hold.",
        threatResponse = "Escalates illusions if fear works; turns vicious and erratic if fear is overcome.",
        environmentalAdaptation = "Turns quiet towns and shadow realms into carnival traps.",
        specialBehavior = "Fear-Responsive Influence: power drops notably when Saviours conquer fear (`FEAR_BROKEN`).",
        weaknessExploitation = "Saviours with high Bond/Courage shatter its illusions and halt regeneration.",
        retreatOrNegotiation = "Lures with false bargains; retreats into deep hibernation only if starved of fear.",
        availableStates = setOf(
          EnemyBehaviorState.IDLE,
          EnemyBehaviorState.ALERT,
          EnemyBehaviorState.ATTACKING,
          EnemyBehaviorState.ADAPTING,
          EnemyBehaviorState.RETREATING,
          EnemyBehaviorState.SPECIAL_ABILITY,
          EnemyBehaviorState.DEFEATED,
        ),
        abilities = listOf(
          CharacterAbility(
            id = "pennywise_fear_lure",
            name = "Deadlights Fear Manipulation",
            description = "Projects hypnotic fear illusions tailored to the Saviour's deepest dread.",
            effectSummary = "Drains Stability & Integrity unless `FEAR_BROKEN` is active.",
            category = AbilityCategory.SPECIAL_ATTACK,
            rangeOrArea = "Line-of-sight mind trap",
            cooldownTurns = 2,
            conditionSummary = "Weakened dramatically once characters overcome fear.",
            limitations = "Fails against unbroken courage or high Saviour Bond.",
            environmentalInteraction = "Blooms in dark or emotional worlds.",
            counterplayHint = "Rally Saviour Bond or execute a Fearless Counter to trigger `FEAR_BROKEN`.",
            visualEffect = "Three swirling amber-crimson Deadlight spheres",
            audioEffect = "Twisted carnival chime & heartbeat thump",
            baseDamage = 12,
            baseThreatShift = 8,
            stabilityImpact = -7,
            appliesEnvFlag = "FEAR_SURGE",
          ),
          CharacterAbility(
            id = "pennywise_shapeshift",
            name = "Shapeshifting Ambush",
            description = "Morphs mid-step into jagged monstrous forms.",
            effectSummary = "Unpredictable strike that adapts form after every exchange.",
            category = AbilityCategory.NORMAL_ATTACK,
            rangeOrArea = "Variable melee/reach",
            cooldownTurns = 0,
            conditionSummary = "Always available.",
            limitations = "Shapeshifting falters when called out calmly.",
            environmentalInteraction = "Blends into local fauna or ruins.",
            counterplayHint = "Hold firm focus and punish mid-morph.",
            visualEffect = "Distorted morphing crimson silhouette",
            audioEffect = "Distorted giggle into monstrous snap",
            baseDamage = 9,
            baseThreatShift = 5,
            stabilityImpact = -3,
          ),
          CharacterAbility(
            id = "pennywise_regen",
            name = "Dread-Fed Regeneration",
            description = "Mends wounds by drinking residual fear from the battlefield.",
            effectSummary = "Gains shielding and raises threat unless `FEAR_BROKEN` is active.",
            category = AbilityCategory.DEFENSIVE,
            rangeOrArea = "Self",
            cooldownTurns = 3,
            conditionSummary = "Blocked or halved if `FEAR_BROKEN` is active.",
            limitations = "Useless against fearless opponents.",
            environmentalInteraction = "Draws from Horror & Emotion realms.",
            counterplayHint = "Break fear with Saviour abilities before Pennywise heals.",
            visualEffect = "Floating pale embers reforming armor",
            audioEffect = "Whispering chorus",
            baseDamage = 2,
            baseThreatShift = 5,
            shieldGain = 16,
            stabilityImpact = -2,
          ),
        ),
      )
    },

    "E-015" to { e ->
      CharacterBehaviourProfile(
        entityId = e.id,
        intelligenceLevel = IntelligenceLevel.CUNNING_PREDATOR,
        canSpeak = false,
        personality = "Fierce, unyielding underworld guardian bound by territorial duty and immune to panic.",
        aggressionLevel = 8,
        preferredBehavior = "Locks down territory thresholds while three heads monitor separate flanks and hazards simultaneously.",
        movementBehavior = "Grounded, immovable patrol stances blocking exit/threshold lanes.",
        abilityUsageStyle = "Coordinates three-headed perception counters with colossal territorial mauling.",
        defensiveBehavior = "Fortifies territory (`TERRITORY_FORTIFIED`) and shrugs off fear effects completely.",
        threatResponse = "Each head tracks a distinct threat vector—flanking, aerial, or law manipulation.",
        environmentalAdaptation = "Anchors gates, thresholds, and underworld strata tightly.",
        specialBehavior = "Three-Headed Perception: immune to fear; independent heads react simultaneously to distinct player tactics.",
        weaknessExploitation = "Bound to guard its zone—luring or soothing music/oaths can bypass its aggression.",
        retreatOrNegotiation = "Never flees its post; stands until neutralized or satisfied that the threshold is respected.",
        availableStates = setOf(
          EnemyBehaviorState.IDLE,
          EnemyBehaviorState.ALERT,
          EnemyBehaviorState.ATTACKING,
          EnemyBehaviorState.DEFENDING,
          EnemyBehaviorState.SPECIAL_ABILITY,
          EnemyBehaviorState.DEFEATED,
        ),
        abilities = listOf(
          CharacterAbility(
            id = "cerberus_three_heads",
            name = "Three-Headed Vigilance",
            description = "Left, Center, and Right heads track physical, stealth, and arcane threats simultaneously.",
            effectSummary = "Adapts to ambush attempts, raises shield (`TERRITORY_FORTIFIED`), and prevents easy flanks.",
            category = AbilityCategory.DEFENSIVE,
            rangeOrArea = "360-degree threshold watch",
            cooldownTurns = 2,
            conditionSummary = "Reacts to stealth or multi-fighter flanking.",
            limitations = "Stationary territorial focus.",
            environmentalInteraction = "Locks portal exits.",
            counterplayHint = "Respect threshold laws or distract one head with harmonic/divine counters.",
            visualEffect = "Three glowing crimson-gold hound sigils scanning outward",
            audioEffect = "Tri-layered deep guardian growl",
            baseDamage = 6,
            baseThreatShift = 5,
            shieldGain = 18,
            stabilityImpact = -2,
            appliesEnvFlag = "TERRITORY_FORTIFIED",
          ),
          CharacterAbility(
            id = "cerberus_maw_crush",
            name = "Triple-Maw Gatekeeper Assault",
            description = "All three heads strike in staggered cadence to crush trespassers.",
            effectSummary = "High physical Integrity damage.",
            category = AbilityCategory.NORMAL_ATTACK,
            rangeOrArea = "Wide frontal arc",
            cooldownTurns = 0,
            conditionSummary = "Always available.",
            limitations = "Shorter reach if Saviour stays airborne.",
            environmentalInteraction = "Cracks stone gates.",
            counterplayHint = "Use aerial mobility or protective shields.",
            visualEffect = "Triple crimson fang shockwaves",
            audioEffect = "Resonant threefold bark",
            baseDamage = 11,
            baseThreatShift = 6,
            stabilityImpact = -3,
          ),
          CharacterAbility(
            id = "cerberus_gate_seal",
            name = "Underworld Threshold Lock",
            description = "Enforces absolute territorial ward across the battlefield.",
            effectSummary = "Suppresses reckless rushes while strengthening Cerberus's stance.",
            category = AbilityCategory.ENVIRONMENTAL,
            rangeOrArea = "Gate perimeter",
            cooldownTurns = 3,
            conditionSummary = "Phase 2+ territorial lockdown.",
            limitations = "Doesn't chase if intruders remain outside the boundary.",
            environmentalInteraction = "Reinforces underworld & threshold realms.",
            counterplayHint = "Use Realm Law or diplomatic passage seals.",
            visualEffect = "Runic iron chains ringing the arena",
            audioEffect = "Heavy gate slam & chain rattle",
            baseDamage = 8,
            baseThreatShift = 7,
            shieldGain = 12,
            stabilityImpact = 2,
            appliesEnvFlag = "TERRITORY_FORTIFIED",
          ),
        ),
      )
    },

    "E-018" to { e ->
      CharacterBehaviourProfile(
        entityId = e.id,
        intelligenceLevel = IntelligenceLevel.HUMAN_GENIUS,
        canSpeak = true,
        personality = "Guarded, sharp-witted Gorgon; forces every opponent to respect sightlines and positioning.",
        aggressionLevel = 7,
        preferredBehavior = "Establishes gaze-lock hazard zones (`GAZE_LOCK_HAZARD`) so direct visual engagement punishes rash attackers.",
        movementBehavior = "Glides fluidly behind pillars and reflective angles to trap sightlines.",
        abilityUsageStyle = "Leads with Petrifying Gaze setup, punishes direct rushes with petrification, and lashes with serpentine hair.",
        defensiveBehavior = "Uses enhanced perception and stone cover to protect blind angles.",
        threatResponse = "Repositions immediately when opponents adopt indirect vision or mirrored shields.",
        environmentalAdaptation = "Dominates pillar-filled ruins, temples, and mirror realms.",
        specialBehavior = "Petrifying Gaze Mechanic: forces players to use indirect vision, stealth, or mirrored cover.",
        weaknessExploitation = "Reflective surfaces and indirect vision counters turn her gaze against her.",
        retreatOrNegotiation = "May parley guardedly in mythological/neutral realms if respect is shown.",
        availableStates = setOf(
          EnemyBehaviorState.ALERT,
          EnemyBehaviorState.ATTACKING,
          EnemyBehaviorState.DEFENDING,
          EnemyBehaviorState.ADAPTING,
          EnemyBehaviorState.NEGOTIATING,
          EnemyBehaviorState.SPECIAL_ABILITY,
          EnemyBehaviorState.DEFEATED,
        ),
        abilities = listOf(
          CharacterAbility(
            id = "medusa_petrifying_gaze",
            name = "Petrifying Gaze",
            description = "Locks direct sightlines with petrifying light (`GAZE_LOCK_HAZARD`).",
            effectSummary = "Punishes direct frontal strikes and threatens instant petrification shock.",
            category = AbilityCategory.SIGNATURE,
            rangeOrArea = "Direct visual cone",
            cooldownTurns = 2,
            conditionSummary = "Active sightline hazard.",
            limitations = "Neutralized by indirect vision, smoke/blindfighting, or mirrored shields.",
            environmentalInteraction = "Reflects off mirrors in Mirror/Crystal realms.",
            counterplayHint = "Use Stealth, Indirect Vision, or Mirror Barrier instead of Direct Clash!",
            visualEffect = "Piercing emerald-amber gaze beam & stone-dust sparks",
            audioEffect = "Sharp viper hiss & crystal chime",
            baseDamage = 13,
            baseThreatShift = 9,
            stabilityImpact = -4,
            appliesEnvFlag = "GAZE_LOCK_HAZARD",
          ),
          CharacterAbility(
            id = "medusa_serpentine_lash",
            name = "Serpentine Hair Counter-Lash",
            description = "Venomous serpentine hair snaps at anyone approaching in blind spots.",
            effectSummary = "Fast defensive-counter strike.",
            category = AbilityCategory.NORMAL_ATTACK,
            rangeOrArea = "Close perimeter",
            cooldownTurns = 0,
            conditionSummary = "Always available.",
            limitations = "Short range.",
            environmentalInteraction = "Uses ruined pillars for cover.",
            counterplayHint = "Attack from range or after clearing Gaze Lock.",
            visualEffect = "Multi-arc emerald fang flashes",
            audioEffect = "Chorus of sharp hisses",
            baseDamage = 8,
            baseThreatShift = 5,
            stabilityImpact = -2,
          ),
          CharacterAbility(
            id = "medusa_gorgon_resilience",
            name = "Stone-Skin Gorgon Guard",
            description = "Coils behind carved stone cover to harden defenses.",
            effectSummary = "Grants solid defensive shield while resetting gaze angle.",
            category = AbilityCategory.DEFENSIVE,
            rangeOrArea = "Self & cover",
            cooldownTurns = 2,
            conditionSummary = "Used when pressured by indirect attacks.",
            limitations = "Requires cover; open to heavy area shatter.",
            environmentalInteraction = "Strengthened in ancient ruins.",
            counterplayHint = "Use Realm Law or area abilities to strip cover.",
            visualEffect = "Slate-gold protective aura",
            audioEffect = "Stone grinding lock",
            baseDamage = 3,
            baseThreatShift = 3,
            shieldGain = 15,
            stabilityImpact = 0,
          ),
        ),
      )
    },

    "E-040" to { e ->
      CharacterBehaviourProfile(
        entityId = e.id,
        intelligenceLevel = IntelligenceLevel.ANIMAL_INSTINCT,
        canSpeak = false,
        personality = "Colossal primordial leviathan; non-verbal terror of the deep seas.",
        aggressionLevel = 9,
        preferredBehavior = "Reshapes currents into violent maelstroms (`WATER_SURGE`) and crushes vessels with tentacles.",
        movementBehavior = "Submerges beneath deep water between colossal tentacle sweeps.",
        abilityUsageStyle = "Controls water currents first, then batters with tentacle slams.",
        defensiveBehavior = "Drops beneath deep currents to absorb shockwaves.",
        threatResponse = "Rages harder in deep oceans; sluggish and exposed in arid/dry realms.",
        environmentalAdaptation = "Maximum dominance in deep aquatic maps; sharply diminished outside water.",
        specialBehavior = "Deep Water Titan: manipulates ocean currents and environment directly.",
        weaknessExploitation = "Dry land, desert heat, or freezing the surrounding water severely restricts movement.",
        retreatOrNegotiation = "Non-verbal; submerges back into abyssal trenches if repelled.",
        availableStates = setOf(
          EnemyBehaviorState.IDLE,
          EnemyBehaviorState.PURSUING,
          EnemyBehaviorState.ATTACKING,
          EnemyBehaviorState.DEFENDING,
          EnemyBehaviorState.RETREATING,
          EnemyBehaviorState.SPECIAL_ABILITY,
          EnemyBehaviorState.DEFEATED,
        ),
        abilities = listOf(
          CharacterAbility(
            id = "kraken_current_control",
            name = "Abyssal Current Maelstrom",
            description = "Reshapes surrounding water into crushing whirlpools (`WATER_SURGE`).",
            effectSummary = "Dominant in aquatic environments; minimal impact on dry worlds.",
            category = AbilityCategory.ENVIRONMENTAL,
            rangeOrArea = "Entire sea sector",
            cooldownTurns = 2,
            conditionSummary = "Full strength in Aquatic/Deep Water maps.",
            limitations = "Greatly weakened outside water environments.",
            environmentalInteraction = "Creates `WATER_SURGE` hazard.",
            counterplayHint = "Anchor dry-ground laws, fly above tides, or freeze currents.",
            visualEffect = "Colossal swirling deep-blue vortex",
            audioEffect = "Thunderous oceanic roar",
            baseDamage = 12,
            baseThreatShift = 8,
            stabilityImpact = -8,
            appliesEnvFlag = "WATER_SURGE",
            requiresEnv = "WATER",
          ),
          CharacterAbility(
            id = "kraken_tentacle_slam",
            name = "Colossal Tentacle Slam",
            description = "Sweeps mountain-sized tentacles across the arena.",
            effectSummary = "Massive physical blow; hits harder in water.",
            category = AbilityCategory.NORMAL_ATTACK,
            rangeOrArea = "Wide arena sweep",
            cooldownTurns = 0,
            conditionSummary = "Always available.",
            limitations = "Sluggish recovery on dry terrain.",
            environmentalInteraction = "Shatters docks and islands.",
            counterplayHint = "Use aerial mobility or target extended limbs.",
            visualEffect = "Giant crimson-shadow tentacle impact",
            audioEffect = "Water explosion & hull splinter",
            baseDamage = 11,
            baseThreatShift = 6,
            stabilityImpact = -4,
          ),
          CharacterAbility(
            id = "kraken_submerge",
            name = "Abyssal Trench Submersion",
            description = "Dives beneath dark currents to evade and regroup.",
            effectSummary = "Generates high shield in water; minimal defense on dry land.",
            category = AbilityCategory.DEFENSIVE,
            rangeOrArea = "Self",
            cooldownTurns = 3,
            conditionSummary = "Used at high Boss Threat or injury in aquatic realms.",
            limitations = "Ineffective away from deep water.",
            environmentalInteraction = "Requires deep water.",
            counterplayHint = "Strike with shockwaves or electric/acoustic ripples.",
            visualEffect = "Dark abyssal ink & bubbling surge",
            audioEffect = "Deep sonar boom",
            baseDamage = 4,
            baseThreatShift = 4,
            shieldGain = 18,
            stabilityImpact = -2,
            requiresEnv = "WATER",
          ),
        ),
      )
    },

    "E-036" to { e ->
      CharacterBehaviourProfile(
        entityId = e.id,
        intelligenceLevel = IntelligenceLevel.SUPERNATURAL_MASTERMIND,
        canSpeak = true,
        personality = "Capricious, cunning ancient witch who delights in riddles, enchanted bargains, and arcane tests.",
        aggressionLevel = 6,
        preferredBehavior = "Tests visitors with magical rules and enchanted dwelling shifts before unleashing ancient hexes.",
        movementBehavior = "Relocates via her enchanted chicken-legged dwelling or flight.",
        abilityUsageStyle = "Mixes enchanted bargains (negotiation states) with hexes and terrain magic.",
        defensiveBehavior = "Wards her enchanted dwelling against brute force.",
        threatResponse = "Shifts from whimsical bargaining to ruthless curses if disrespected or cheated.",
        environmentalAdaptation = "Turns forests and arcane domains into living traps.",
        specialBehavior = "Arcane Bargain & Dwelling Control: can enter `NEGOTIATING` state with conditional rules.",
        weaknessExploitation = "Honoring the exact wording of her magical rules or breaking her dwelling's ward.",
        retreatOrNegotiation = "Actively offers strange bargains and may withdraw if outwitted under her own rules.",
        availableStates = setOf(
          EnemyBehaviorState.IDLE,
          EnemyBehaviorState.INVESTIGATING,
          EnemyBehaviorState.ALERT,
          EnemyBehaviorState.ATTACKING,
          EnemyBehaviorState.DEFENDING,
          EnemyBehaviorState.NEGOTIATING,
          EnemyBehaviorState.RETREATING,
          EnemyBehaviorState.SPECIAL_ABILITY,
          EnemyBehaviorState.DEFEATED,
        ),
        abilities = listOf(
          CharacterAbility(
            id = "babayaga_dwelling",
            name = "Enchanted Dwelling Shift",
            description = "Commands her enchanted hut to stride across the battlefield and alter local magic.",
            effectSummary = "Gains strong magical shielding and reshapes terrain hazards.",
            category = AbilityCategory.ENVIRONMENTAL,
            rangeOrArea = "Field-wide hut perimeter",
            cooldownTurns = 2,
            conditionSummary = "Available in any phase.",
            limitations = "Requires chanting or dwelling anchor.",
            environmentalInteraction = "Amplified in Forests & Arcane realms.",
            counterplayHint = "Speak the counter-rule or breach the threshold.",
            visualEffect = "Swirling emerald-amber rune circle beneath hovering hut",
            audioEffect = "Creaking timber & arcane bell",
            baseDamage = 7,
            baseThreatShift = 6,
            shieldGain = 16,
            stabilityImpact = -5,
            appliesEnvFlag = "ARCANE_HEX",
          ),
          CharacterAbility(
            id = "babayaga_bargain",
            name = "Witch's Conditional Bargain",
            description = "Forces an arcane rule onto the encounter—break it and suffer a curse.",
            effectSummary = "Pressures Stability and tests whether the Saviour respects Realm Law.",
            category = AbilityCategory.CONDITIONAL,
            rangeOrArea = "Verbal pact",
            cooldownTurns = 3,
            conditionSummary = "Used during mid-battle negotiation/testing phases.",
            limitations = "Respecting the pact turns it neutral or beneficial.",
            environmentalInteraction = "Binds tightly to Covenant/Law realms.",
            counterplayHint = "Choose Realm Law or Recon choices to outwit the bargain!",
            visualEffect = "Golden-crimson parchment runes unfurling",
            audioEffect = "Raspy chuckle & chime",
            baseDamage = 6,
            baseThreatShift = 7,
            stabilityImpact = -4,
          ),
          CharacterAbility(
            id = "babayaga_ancient_hex",
            name = "Ancient Cursed Hex",
            description = "Unleashes centuries-old Slavic sorcery.",
            effectSummary = "Heavy arcane strike draining Integrity and Stability.",
            category = AbilityCategory.SPECIAL_ATTACK,
            rangeOrArea = "Targeted spell",
            cooldownTurns = 1,
            conditionSummary = "Escalation strike if bargain is defied.",
            limitations = "Disrupted by purifying magic or wards.",
            environmentalInteraction = "Draws from shadows and forest spirits.",
            counterplayHint = "Raise Saviour barriers or purifying rituals.",
            visualEffect = "Violet-crimson hex bolts",
            audioEffect = "Crackling arcane thunder",
            baseDamage = 12,
            baseThreatShift = 7,
            stabilityImpact = -6,
          ),
        ),
      )
    },

    "E-025" to { e ->
      unknownProfile(
        entity = e,
        intelligence = IntelligenceLevel.UNKNOWN,
        canSpeak = true,
        personality = "Enigmatic creator of the Hero team and Master of DarkHeroes; true motives remain UNKNOWN.",
        knownNote = "Only Hero creation and DarkHeroes mastery are confirmed; deeper abilities remain UNKNOWN.",
      )
    },
    "E-058" to { e ->
      unknownProfile(
        entity = e,
        intelligence = IntelligenceLevel.UNKNOWN,
        canSpeak = false,
        personality = "Unclassified anomaly whose nature and motives remain UNKNOWN.",
        knownNote = "Abilities not yet established beyond reality interference.",
      )
    },
    "E-030" to { e ->
      unknownProfile(
        entity = e,
        intelligence = IntelligenceLevel.UNKNOWN,
        canSpeak = false,
        personality = "Unconfirmed mounted spectral figure; background remains UNKNOWN.",
        knownNote = "Mounted spectral pursuit noted; deeper abilities UNKNOWN.",
      )
    },
    "E-074" to { e ->
      unknownProfile(
        entity = e,
        intelligence = IntelligenceLevel.UNKNOWN,
        canSpeak = false,
        personality = "Unclassified reality anomaly; origin and full nature remain UNKNOWN.",
        knownNote = "Time-governed erasure observed; full capabilities UNKNOWN.",
      )
    },
    "E-100" to { e ->
      unknownProfile(
        entity = e,
        intelligence = IntelligenceLevel.UNKNOWN,
        canSpeak = false,
        personality = "Terminal existential anomaly at the boundary of Dimension Zero; nature UNKNOWN.",
        knownNote = "Existential energy detected; final-state ability remains UNKNOWN.",
      )
    },
    "E-X02" to { e ->
      unknownProfile(
        entity = e,
        intelligence = IntelligenceLevel.UNKNOWN,
        canSpeak = true,
        personality = "Mysterious Incursion trigger; motives and true limits remain UNKNOWN.",
        knownNote = "Confirmed to trigger cross-dimensional Incursions; full limits UNKNOWN.",
      )
    },
  )

  private fun unknownProfile(
    entity: Entity,
    intelligence: IntelligenceLevel,
    canSpeak: Boolean,
    personality: String,
    knownNote: String,
  ): CharacterBehaviourProfile {
    val firstPower = entity.primaryPower
    return CharacterBehaviourProfile(
      entityId = entity.id,
      intelligenceLevel = intelligence,
      canSpeak = canSpeak,
      personality = personality,
      aggressionLevel = 6,
      preferredBehavior = "Unpredictable anomaly behavior; acts only within confirmed observations ($firstPower).",
      movementBehavior = "UNKNOWN — irregular dimensional shifts observed.",
      abilityUsageStyle = "Relies on $firstPower while deeper abilities remain UNKNOWN.",
      defensiveBehavior = "UNKNOWN — emits destabilizing interference when pressed.",
      threatResponse = "Responds erratically to sustained confrontation.",
      environmentalAdaptation = "Causes subtle reality distortions around active seams.",
      specialBehavior = knownNote,
      weaknessExploitation = "UNKNOWN — steady observation and Realm Law anchoring recommended.",
      retreatOrNegotiation = "UNKNOWN",
      availableStates = setOf(
        EnemyBehaviorState.IDLE,
        EnemyBehaviorState.ALERT,
        EnemyBehaviorState.ATTACKING,
        EnemyBehaviorState.SPECIAL_ABILITY,
        EnemyBehaviorState.DEFEATED,
      ),
      abilities = listOf(
        CharacterAbility(
          id = "${entity.id.lowercase()}_confirmed_power",
          name = firstPower,
          description = "Observed baseline phenomenon associated with ${entity.name}.",
          effectSummary = "Applies destabilizing anomaly pressure (balance values PROPOSED).",
          category = AbilityCategory.SPECIAL_ATTACK,
          rangeOrArea = "UNKNOWN / Irregular",
          cooldownTurns = 1,
          conditionSummary = "Only confirmed manifestation on record.",
          limitations = "Deeper capabilities remain UNKNOWN.",
          environmentalInteraction = "Strains local dimensional stability.",
          counterplayHint = "Anchor Realm Laws and gather Recon intel.",
          visualEffect = "Static anomaly flicker",
          audioEffect = "Low phase distortion",
          baseDamage = 9,
          baseThreatShift = 6,
          stabilityImpact = -6,
        ),
      ),
      unknownFieldsNote = knownNote,
    )
  }

  private fun buildDerivedProfile(entity: Entity): CharacterBehaviourProfile {
    val tags = entity.powerTags
    val cls = entity.entityClass.lowercase()

    val isAnimal = "beast" in cls || "cryptid" in cls || "hound" in cls || "wyrm" in cls || "bird" in cls ||
      (PowerTag.STRENGTH_BRUTE in tags && PowerTag.TECH_CRAFT !in tags && PowerTag.MAGIC_RITUAL !in tags && PowerTag.ILLUSION_MIND !in tags && entity.grade != EntityGrade.S)
    val isMastermind = PowerTag.TECH_CRAFT in tags || "emperor" in cls || "architect" in cls || "mastermind" in cls ||
      "judge" in cls || "observer" in cls || "ruler" in cls || "warlord" in cls || "merchant" in cls
    val isWarrior = "warrior" in cls || "swordsman" in cls || "guardian" in cls || "sentinel" in cls || "knight" in cls || "vessel" in cls
    val isEnigma = entity.grade == EntityGrade.UNCLASSIFIED || "cosmic" in cls || "primordial" in cls || "fragmented" in cls

    val intelligence = when {
      entity.grade == EntityGrade.UNCLASSIFIED -> IntelligenceLevel.UNKNOWN
      isMastermind -> IntelligenceLevel.SUPERNATURAL_MASTERMIND
      isEnigma -> IntelligenceLevel.COSMIC_ENIGMA
      isAnimal -> IntelligenceLevel.ANIMAL_INSTINCT
      isWarrior -> IntelligenceLevel.TACTICAL_WARRIOR
      PowerTag.ILLUSION_MIND in tags || PowerTag.MAGIC_RITUAL in tags -> IntelligenceLevel.HUMAN_GENIUS
      else -> IntelligenceLevel.CUNNING_PREDATOR
    }

    val canSpeak = !isAnimal && entity.grade != EntityGrade.UNCLASSIFIED &&
      "slasher" !in cls && "executioner" !in cls && "pursuer" !in cls

    val states = buildSet {
      add(EnemyBehaviorState.IDLE)
      add(EnemyBehaviorState.ALERT)
      add(EnemyBehaviorState.ATTACKING)
      add(EnemyBehaviorState.SPECIAL_ABILITY)
      add(EnemyBehaviorState.DEFEATED)
      if (PowerTag.SPEED_STEALTH in tags || PowerTag.ILLUSION_MIND in tags) add(EnemyBehaviorState.INVESTIGATING)
      if (PowerTag.STRENGTH_BRUTE in tags || PowerTag.SPEED_STEALTH in tags) add(EnemyBehaviorState.PURSUING)
      if (PowerTag.BARRIER_GUARD in tags || isMastermind || isWarrior) add(EnemyBehaviorState.DEFENDING)
      if (PowerTag.ADAPTIVE_ABSORB in tags || isMastermind) add(EnemyBehaviorState.ADAPTING)
      if (isMastermind || "merchant" in cls || "judge" in cls || "gatekeeper" in entity.name.lowercase()) {
        add(EnemyBehaviorState.NEGOTIATING)
      }
      if (!isAnimal) add(EnemyBehaviorState.RETREATING)
    }

    val abilities = entity.powers.take(4).mapIndexed { idx, powerName ->
      val cat = when (idx) {
        0 -> AbilityCategory.NORMAL_ATTACK
        1 -> if (PowerTag.BARRIER_GUARD in tags) AbilityCategory.DEFENSIVE else AbilityCategory.SPECIAL_ATTACK
        2 -> if (PowerTag.AQUATIC in tags || PowerTag.ILLUSION_MIND in tags || PowerTag.TIME_REALITY in tags) {
          AbilityCategory.ENVIRONMENTAL
        } else AbilityCategory.SPECIAL_ATTACK
        else -> AbilityCategory.SIGNATURE
      }
      val envReq = when {
        PowerTag.AQUATIC in tags && ("water" in powerName.lowercase() || "swim" in powerName.lowercase()) -> "WATER"
        "dream" in powerName.lowercase() -> "DREAM"
        else -> null
      }
      val envFlag = when {
        PowerTag.AQUATIC in tags && idx >= 1 -> "WATER_SURGE"
        PowerTag.ILLUSION_MIND in tags && idx >= 1 -> "ILLUSION_VEIL"
        PowerTag.SONIC_FEAR in tags && idx >= 1 -> "FEAR_SURGE"
        else -> null
      }
      val isDef = cat == AbilityCategory.DEFENSIVE
      CharacterAbility(
        id = "${entity.id.lowercase()}_p$idx",
        name = powerName,
        description = "${entity.name} deploys $powerName (${entity.entityClass}, ${entity.origin}).",
        effectSummary = if (isDef) {
          "Raises defensive shielding and stabilizes stance (PROPOSED)."
        } else {
          "Applies ${powerName.lowercase()} pressure against Integrity & Stability (PROPOSED)."
        },
        category = cat,
        rangeOrArea = when {
          PowerTag.FLIGHT_AERIAL in tags || PowerTag.SONIC_FEAR in tags -> "Long-range arena arc"
          PowerTag.TIME_REALITY in tags || PowerTag.ILLUSION_MIND in tags -> "Field-wide zone"
          else -> "Close-to-mid combat range"
        },
        cooldownTurns = when (cat) {
          AbilityCategory.NORMAL_ATTACK -> 0
          AbilityCategory.SIGNATURE -> 3
          else -> 2
        },
        conditionSummary = if (envReq != null) "Stronger in $envReq environments." else "Triggered by ${entity.name}'s tactical rules.",
        limitations = when {
          envReq == "WATER" -> "Significantly weaker away from water."
          envReq == "DREAM" -> "Limited outside dream environments."
          else -> "Bound by ${entity.grade.badge} energy pacing and cooldowns."
        },
        environmentalInteraction = when {
          PowerTag.AQUATIC in tags -> "Surges in Aquatic realms."
          PowerTag.TECH_CRAFT in tags -> "Synchronizes with High-Tech/Code realms."
          PowerTag.TIME_REALITY in tags -> "Alters Temporal & Spatial seams."
          PowerTag.VOID_CORRUPTION in tags -> "Corrupts fragile terrain."
          else -> "Interacts dynamically with ${entity.origin} lore conditions."
        },
        counterplayHint = when {
          PowerTag.BARRIER_GUARD in tags -> "Shatter shields with Realm Law or Stealth flanks."
          PowerTag.ILLUSION_MIND in tags -> "Anchor truth/perception or build Saviour Bond."
          PowerTag.AQUATIC in tags -> "Fight away from deep water or alter realm footing."
          else -> "Use Saviour counter powers or exploit local Realm Law."
        },
        visualEffect = when {
          PowerTag.VOID_CORRUPTION in tags -> "Dark void tendrils & ember fracture"
          PowerTag.TIME_REALITY in tags -> "Golden chronal ring distortion"
          PowerTag.AQUATIC in tags -> "Surging azure-crimson current"
          PowerTag.MAGIC_RITUAL in tags -> "Inscribed ritual rune flare"
          else -> "Focused kinetic burst"
        },
        audioEffect = when {
          PowerTag.SONIC_FEAR in tags && cat == AbilityCategory.SIGNATURE -> "Resonant terror shriek & sub-bass tremor"
          PowerTag.SONIC_FEAR in tags -> "Echoing resonant dread wave"
          PowerTag.TECH_CRAFT in tags && cat == AbilityCategory.SIGNATURE -> "High-voltage cyber lock & plasma discharge"
          PowerTag.TECH_CRAFT in tags -> "Electronic lock & pulse discharge"
          PowerTag.AQUATIC in tags -> "Pressurized tidal surge & deep sonar thump"
          PowerTag.ILLUSION_MIND in tags -> "Phase-shifted phantom whisper & warped chime"
          PowerTag.TIME_REALITY in tags -> "Inverted chronal snap & harmonic fracture"
          PowerTag.MAGIC_RITUAL in tags -> "Chanted hex cadence & crystalline rune ring"
          PowerTag.VOID_CORRUPTION in tags -> "Sub-void static tear & hollow abyssal hum"
          PowerTag.FLIGHT_AERIAL in tags -> "Supersonic wing-shear gust & diving screech"
          PowerTag.SPEED_STEALTH in tags -> "Razor-wind slash & sudden vanish snap"
          PowerTag.ADAPTIVE_ABSORB in tags -> "Siphoning chitinous snarl & bio-shift pulse"
          PowerTag.BARRIER_GUARD in tags -> "Heavy obsidian clang & kinetic ward hum"
          cat == AbilityCategory.SIGNATURE -> "${entity.entityClass} apex roar & shockwave boom"
          else -> "Sharp kinetic impact crack & ${entity.grade.badge} snarl"
        },
        baseDamage = when (cat) {
          AbilityCategory.NORMAL_ATTACK -> 8
          AbilityCategory.DEFENSIVE -> 3
          AbilityCategory.SIGNATURE -> 14
          else -> 10
        },
        baseThreatShift = if (isDef) 3 else 6,
        shieldGain = if (isDef) 14 else 0,
        stabilityImpact = if (cat == AbilityCategory.ENVIRONMENTAL || cat == AbilityCategory.SIGNATURE) -6 else -3,
        appliesEnvFlag = envFlag,
        requiresEnv = envReq,
      )
    }

    val aggression = when {
      entity.grade == EntityGrade.S && PowerTag.STRENGTH_BRUTE in tags -> 9
      PowerTag.BARRIER_GUARD in tags -> 5
      entity.grade == EntityGrade.B -> 5
      else -> 7
    }

    return CharacterBehaviourProfile(
      entityId = entity.id,
      intelligenceLevel = intelligence,
      canSpeak = canSpeak,
      personality = "${entity.entityClass} from ${entity.origin}; fights strictly with established capabilities.",
      aggressionLevel = aggression,
      preferredBehavior = "Prioritizes ${entity.primaryPower} paired with ${entity.secondaryPower} under ${intelligence.label} decision logic.",
      movementBehavior = when {
        PowerTag.FLIGHT_AERIAL in tags -> "Airborne sweeps controlling vertical angles."
        PowerTag.SPEED_STEALTH in tags -> "Rapid flanking and sudden angle shifts."
        PowerTag.AQUATIC in tags -> "Fluid submerged surges when water is available."
        else -> "Measured territorial positioning."
      },
      abilityUsageStyle = "Rotates ${entity.powers.joinToString(", ")} according to threat and cooldowns.",
      defensiveBehavior = if (PowerTag.BARRIER_GUARD in tags) {
        "Prioritizes protective barriers when pressed."
      } else {
        "Maintains pressure or repositions when Integrity/Threat balance shifts."
      },
      threatResponse = if (isAnimal) "Reacts instinctively with escalated aggression." else "Assesses threats and shifts abilities.",
      environmentalAdaptation = if (PowerTag.AQUATIC in tags) {
        "Strongest in water; guarded away from water."
      } else {
        "Adapts stance to match compatible Dimension traits."
      },
      specialBehavior = "Signature focus: ${entity.powers.lastOrNull() ?: entity.primaryPower}.",
      weaknessExploitation = "Exploits reckless direct rushes when unshielded.",
      retreatOrNegotiation = if (EnemyBehaviorState.NEGOTIATING in states) {
        "Open to conditional truce or calculated tactical withdrawal."
      } else if (isAnimal) {
        "Does not negotiate; retreats only when physically overwhelmed."
      } else {
        "Withdraws through dimensional seams if containment holds."
      },
      availableStates = states,
      abilities = abilities,
    )
  }
}
