#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
mkdir -p backend/build
javac --release 17 -encoding UTF-8 -d backend/build backend/src/*.java backend/tests/*.java
for check in PetSystemCheck PetTcpCheck BattleAchievementsCheck MixedMapsBotsCheck SelectedPcMapsCheck MapScaleCheck FightTitlesCheck SequenceHF5Check TribalDamageHF4Check TribalHF3Check TribalBotWireCheck TribalHotfix7918Check TribalWavesCheck BulanSequenceCheck DungeonRetreat7918Check Sulan7915Check Fix7914Check SulanAdds7913Check Sulan7912Check DungeonLevels7911Check Raid798Check Loading796Check Ranking794Check Conversion793Check Features793Check Fix791Check Vip790Check VipTcp790Check CardsPresence790Check Update788Check Gift786Check GiftVipExpHF14Check RetentionHF15Check AdminLanCheck Online785Check TribalCheck TribalVideo797Check TribalTcpCheck CraftingChanceCheck WeaponJoinCheck PlayerUiCheck ChunkPrefetchCheck ShotBatchHF10Check SupportPageCheck MatchReturnRegressionCheck ReturnRoomCheck Expansion780Check Gameplay771Check Charge770Check Tcp768Check TcpGameplayCheck Tcp770Check VirtualAuth770Check CloudStoreCheck AuthContract630Check ServerCheck RoomSettingsCheck Protocol630Check Admin750Check RetentionAdmin770Check; do
  java -Djava.awt.headless=true -cp backend/build "$check"
done
