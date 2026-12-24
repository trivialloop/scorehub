# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.23.0]

### Added
- Delete all the score sheets listed by the current game / player filters
- Delete all the played games of a game or of a player from the general statistics

### Changed
- Compact settings screen: grouped cards with an icon, a label and the current value on one row;
  language, theme and score sheets limit are chosen in a radio button dialog
- "Delete all score sheets" button removed from the settings (use the score sheets screen)
- Game help of board games now links to the publisher page when available, instead of Wikipedia

## [1.22.0]

### Added
- Add Forest Shuffle game

### Fixed
- Fixed empty line score sheet
- Fixed screenshot for score sheets

## [1.21.0]

### Changed
- Refacto code

### Fixed
- Fixed player limit in player selection

## [1.20.0]

### Added
- Add parameter to keep screen on
- Add history sheet

## [1.19.0]

### Added
- Add Scrabble game

### Changed
- Increase Harmonies score picker maximum to 100
- Allow edit previous score in Flip7
- Bump dependencies


## [1.18.0]

### Added
- Add import/export scores

### Changed
- Add progression bar during the games
- Add litige information in Belote game


## [1.17.0]

### Added
- Add 7 Wonders game
- Add Hanging Gardens game

### Changed
- UI changes for Akropolis
- UI changes for Belote
- UI changes for Cactus
- UI changes for Cribbage
- UI changes for Escoba
- UI changes for Farkle
- UI changes for Flip 7
- UI changes for Harmonies
- UI changes for Ligretto
- UI changes for Oh Hell
- UI changes for Qwixx
- UI changes for Skyjo
- UI changes for Tarot
- UI changes for Ticket to ride
- UI changes for Wingspan
- UI changes for general stats

## [1.16.0]

### Added
- Add belote game

### Fixed
- Fixed game not always count

## [1.15.0]

### Added
- Add harmonies game

### Changed
- Change ticket to ride objectives selection


## [1.14.0]

### Added
- Add ligretto game
- Add ticket to ride game

### Changed
- Update german language

## [1.13.3]

### Fixed
- Fix edge to edge for free game
- Fix return navigation

## [1.13.2]

### Fixed
- Fix cells in free game

## [1.13.1]

### Fixed
- Fix german language selection

## [1.13.0]

### Added
- Add free game
- Add german language

### Changed
- Update dependencies

## [1.12.1]

### Fixed
- Fix reset games when rotate device

## [1.12.0]

### Added
- Add Qwixx game

### Changed
- Update dependencies

### Fixed
- Fix scroring in Yahtzee
- Fix interface for button navigation

## [1.11.0]

### Added
- Add oh hell game
- Add flip7 game

### Changed
- Increase player number on yahtzee and farkle

### Fixed
- Fix scrollable rounds

## [1.10.0]

### Added
- Add about

### Changed
- Improve user experience for cactus game
- Improve user experience for farkle game
- Improve user experience for skyjo game

### Fixed
- Fix crash at player selection

## [1.9.0]

### Added
- Add akropolis game

### Changed
- Update librairies
- Rework color helper

## [1.8.0]

### Added
- Add farkle game

### Changed
- Change sort selection logic

### Fixed
- Fix workarround edge to edge display

## [1.7.2]

### Changed
- Improve readibility for skyjo game

### Fixed
- Fix edge to edge display for Android 15+
- Add helpers to use the application

## [1.7.1]

### Fixed
- Fix edge to edge display

## [1.7.0]

### Changed
- Update gradle and librairies

### Fixed
- Fix new round when editing last round in Cribbage
- Fix new round when editing last round in Escoba

## [1.6.1]

### Fixed
- Fix color score in Yahtzee

## [1.6.0]

### Added
- Add tarot game

### Changed
- Improve game filter
- Uniformize colors games

## [1.5.0]

### Added
- Add cribbage game

## [1.4.0]

### Added
- Add cactus game
- Add escoba game

## [1.3.0]

### Added
- Add wingspan game

### Changed
- Improve game selection

## [1.2.0]

### Added
- Allow to use custom color for the player

### Changed
- Improve readibility for games
- Improve popup end of games

## [1.1.0]

### Added
- Add Skyjo game

## [1.0.1]

### Fixed
- Fix dark mode

## [1.0.0]

### Added
- Initial release
- Yahtzee game support with full scorecard
- Player management system with custom colors
- Comprehensive statistics tracking
  - Win/loss/draw percentages
  - Best and worst scores per player
  - Player rankings
- Top 20 high scores leaderboard
- Multi-language support (English and French)
- Game history persistence

### Features
- Support for 1+ players per game
- Color-coded player identification
- Automatic player rotation during games
- Statistics screen with detailed player performance
- General statistics with best player and score highlights

[Unreleased]: https://github.com/trivialloop/scorehub/compare/v1.23.0...HEAD
[1.23.0]:https://github.com/trivialloop/scorehub/compare/v1.22.0...v1.23.0
[1.22.0]:https://github.com/trivialloop/scorehub/compare/v1.21.0...v1.22.0
[1.21.0]:https://github.com/trivialloop/scorehub/compare/v1.20.0...v1.21.0
[1.20.0]:https://github.com/trivialloop/scorehub/compare/v1.19.0...v1.20.0
[1.19.0]:https://github.com/trivialloop/scorehub/compare/v1.18.0...v1.19.0
[1.18.0]:https://github.com/trivialloop/scorehub/compare/v1.17.0...v1.18.0
[1.17.0]:https://github.com/trivialloop/scorehub/compare/v1.16.0...v1.17.0
[1.16.0]:https://github.com/trivialloop/scorehub/compare/v1.15.0...v1.16.0
[1.15.0]:https://github.com/trivialloop/scorehub/compare/v1.14.0...v1.15.0
[1.14.0]:https://github.com/trivialloop/scorehub/compare/v1.13.3...v1.14.0
[1.13.3]:https://github.com/trivialloop/scorehub/compare/v1.13.2...v1.13.3
[1.13.2]:https://github.com/trivialloop/scorehub/compare/v1.13.1...v1.13.2
[1.13.1]:https://github.com/trivialloop/scorehub/compare/v1.13.0...v1.13.1
[1.13.0]:https://github.com/trivialloop/scorehub/compare/v1.12.1...v1.13.0
[1.12.1]:https://github.com/trivialloop/scorehub/compare/v1.12.0...v1.12.1
[1.12.0]:https://github.com/trivialloop/scorehub/compare/v1.11.0...v1.12.0
[1.11.0]:https://github.com/trivialloop/scorehub/compare/v1.10.0...v1.11.0
[1.10.0]:https://github.com/trivialloop/scorehub/compare/v1.9.0...v1.10.0
[1.9.0]:https://github.com/trivialloop/scorehub/compare/v1.8.0...v1.9.0
[1.8.0]:https://github.com/trivialloop/scorehub/compare/v1.7.2...v1.8.0
[1.7.2]:https://github.com/trivialloop/scorehub/compare/v1.7.1...v1.7.2
[1.7.1]:https://github.com/trivialloop/scorehub/compare/v1.7.0...v1.7.1
[1.7.0]:https://github.com/trivialloop/scorehub/compare/v1.6.1...v1.7.0
[1.6.1]:https://github.com/trivialloop/scorehub/compare/v1.6.0...v1.6.1
[1.6.0]:https://github.com/trivialloop/scorehub/compare/v1.5.0...v1.6.0
[1.5.0]:https://github.com/trivialloop/scorehub/compare/v1.4.0...v1.5.0
[1.4.0]:https://github.com/trivialloop/scorehub/compare/v1.3.0...v1.4.0
[1.3.0]:https://github.com/trivialloop/scorehub/compare/v1.2.0...v1.3.0
[1.2.0]:https://github.com/trivialloop/scorehub/compare/v1.1.0...v1.2.0
[1.1.0]:https://github.com/trivialloop/scorehub/compare/v1.0.1...v1.1.0
[1.0.1]:https://github.com/trivialloop/scorehub/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/trivialloop/scorehub/releases/tag/v1.0.0
