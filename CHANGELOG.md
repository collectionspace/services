# CollectionSpace Services Changelog

## 9.1.0

* Add stable URL for the public browser script (/cspace-ui/cspacePublicBrowser.js) for external embedders
* Add metrics endpoint (/metrics) which can be enabled with `cspace.metrics.enabled=true`
* Update external blob media handling

## 9.0.1

* Bound DBCP2 JDBC pools with maxWithMillis
* Set validationQuery and testOnBorrow for nuxeo pool
* Use WorkManager to schedule derivative generation

## 9.0.0

* Add home location to collectionobject schema and advanced search
* Denormalize media priority list
* Use the top media priority record for the thumbnail in advanced search results
* Add password complexity requirements to tenant bindings
* Add password validators which verify passwords meet requirements set by tenants
* Enable strict checksum verification so that builds fail on corrupted Maven artifact downloads
* Add database trigger for the fulltext index to strip punctuation

### Bug Fixes

* Fix es indexing of Media records when relating/unrelating to Collection Objects
* Remove de-urning of objectNameControlled refname in the AdvancedSearch API

## 8.3.2

### Bug Fixes

* Fix Nuxeo embedded server failing to start (ZipException / missing hibernate-core) by pointing the nuxeo-server module at the cspace S3 Maven mirror instead of the legacy maven-eu.nuxeo.org repo.

## 8.3.1

### Security
* Disable Doctype declaration on XML preventing external entities from being loaded.

## 8.3.0

* Add new endpoint for returning search results
* Add JDBC_URL_OPTS build parameter
* Add mapping for ElasticSearch imagine ordering
* Add CSV Authority export parameter
* Update notice of inventory completion report
* Update notice of intent to repatriate report
* Update full object with place details report
* Add contentPlaces, materialTechniqueDescription to ES mappings
* Add blob alt text to media responses
* Remove cspace_english namespace search
* Media Handling: Remove any query parameters from file name created, after uploading external media files 

### Bug Fixes

* Remove flickr urls from tests
