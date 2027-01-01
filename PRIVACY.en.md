# Wingmark privacy policy

Russian version: [PRIVACY.md](./PRIVACY.md)

Date: 1 January 2027. Copyright holder: Artyom Kondratyev.

Wingmark is a birdwatching app. There is no account. The journal stays on the phone.

## What stays on the phone

- sightings: species, date, time, coordinates, place name, note;
- your own sighting photos, including ones taken with the camera or chosen from the gallery;
- song recordings, if you saved them;
- theme settings;
- downloaded handbook photos.

This data is not sent to a Wingmark server: there is no such server.

The camera is used only to take your own sighting photo. The gallery opens through the system picker, without access to all photos.

## What goes to the network

When a network is available, the app contacts third-party services:

| Service | What is sent | Why |
|---------|--------------|-----|
| WildEcho | the song recording file | species suggestion from the recording |
| Nominatim / OpenStreetMap | point coordinates or a place search text | place name |
| Open-Meteo | sighting coordinates and date | weather for the sighting |
| OpenStreetMap tile server | the approximate map area | show the map |
| Wikipedia, Wikimedia, iNaturalist | scientific species name | notes and photos |
| GitHub | a request for published Wingmark releases | update check |

These services may see the device IP address. Wingmark does not sell data and does not show ads.

A song recording is sent to WildEcho only when you start identification by song. A sighting point may be sent to Nominatim for a place name and to Open-Meteo for weather.

The update check contacts published Wingmark releases on GitHub. GitHub may see the device IP address. The update file is downloaded only on your command, and installation starts after the system confirmation.

## Android backup

Cloud backup of the journal is turned off. To move records, save a `.wingmark.zip` file in More. That file includes sightings, song recordings, and your own sighting photos.

## How to delete data

Delete a sighting in the journal or uninstall the app. Deleting a sighting also deletes its own photos. A `.wingmark.zip` copy remains wherever you saved it.

## Children

The app is not directed specifically at children and does not collect account data.

## Changes

If this policy changes, the new text will appear in this file and on the Privacy screen.
