/**
 * This document is a part of the source code and related artifacts
 * for CollectionSpace, an open source collections management system
 * for museums and related institutions:
 *
 * http://www.collectionspace.org
 * http://wiki.collectionspace.org
 *
 * Copyright © 2009 Regents of the University of California
 *
 * Licensed under the Educational Community License (ECL), Version 2.0.
 * You may not use this file except in compliance with this License.
 *
 * You may obtain a copy of the ECL 2.0 License at
 * https://source.collectionspace.org/collection-space/LICENSE.txt
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.collectionspace.services.client.test;

import java.io.File;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.collectionspace.serivces.blob.StaticImage;
import org.collectionspace.services.client.CollectionSpaceClient;
import org.collectionspace.services.client.BlobClient;
import org.collectionspace.services.client.PayloadOutputPart;
import org.collectionspace.services.client.PoxPayloadOut;
import org.collectionspace.services.jaxb.AbstractCommonList;
import org.collectionspace.services.blob.BlobsCommon;
import org.collectionspace.services.blob.DimensionSubGroup;
import org.collectionspace.services.blob.MeasuredPartGroup;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.jboss.resteasy.plugins.providers.multipart.MultipartFormDataOutput;
import org.jboss.resteasy.plugins.providers.multipart.OutputPart;

/**
 * BlobServiceTest, carries out tests against a deployed and running Blob Service. <p/>
 * $LastChangedRevision:  $
 * $LastChangedDate:  $
 */
@SuppressWarnings("rawtypes")
public class BlobServiceIT extends AbstractPoxServiceTestImpl<AbstractCommonList, BlobsCommon> {

    private final Logger logger = LoggerFactory.getLogger(BlobServiceIT.class);

    private static final String KNOWN_IMAGE_FILENAME = "01-03-09_1546.jpg";
    private static final int WIDTH_DIMENSION_INDEX = 0;
    private static final int HEIGHT_DIMENSION_INDEX = 1;

    private static final String KNOWN_IMAGE_SIZE = "56261";
    private static final BigDecimal KNOWN_IMAGE_WIDTH = new BigDecimal("640.0");
    private static final BigDecimal KNOWN_IMAGE_HEIGHT = new BigDecimal("480.0");

    private boolean blobCleanup = true;

    @Override
	public String getServicePathComponent() {
		return BlobClient.SERVICE_PATH_COMPONENT;
	}

	@Override
	protected String getServiceName() {
		return BlobClient.SERVICE_NAME;
	}

    @Override
    protected CollectionSpaceClient getClientInstance() throws Exception {
        return new BlobClient();
    }

	@Override
	protected CollectionSpaceClient getClientInstance(String clientPropertiesFilename) throws Exception {
        return new BlobClient(clientPropertiesFilename);
	}

    @Override
    protected AbstractCommonList getCommonList(Response response) {
        return response.readEntity(AbstractCommonList.class);
    }

    /**
     * Sets up create tests.
     */
    @Override
	protected void setupCreate() {
        super.setupCreate();
        String noBlobCleanup = System.getProperty(NO_BLOB_CLEANUP);
    	if (Boolean.TRUE.toString().equalsIgnoreCase(noBlobCleanup)) {
    		//
    		// Don't delete the blobs that we created during the test cycle
    		//
            this.blobCleanup = false;
    	}
    }

    private boolean isBlobCleanup() {
    	return blobCleanup;
    }

    /**
     * Create a blob given a URI
     * @param testName the test name
     * @param uri the uri
     */
    protected void createBlobWithUri(String testName, String uri) throws Exception {
        setupCreate();
        BlobClient client = new BlobClient();

        try (Response res = client.createBlobFromURI(uri)) {
            assertStatusCode(res, testName);
            if (isBlobCleanup()) {
                allResourceIdsCreated.add(extractId(res));
            }
        }
    }

    private Response createBlob(BlobClient client, File file) {
        String mimeType = getMimeType(file);
        MultipartFormDataOutput form = new MultipartFormDataOutput();
        form.addFormData("file", file, MediaType.valueOf(mimeType));
        return client.createBlobFromFormData(form);
    }

    /*
     * For a known image file, make sure we're getting back the correct metadata about it.
     */
    @Test(dataProvider = "testName", dependsOnMethods = {"createBlobWithPost"})
    public void testImageDimensions(String testName) throws Exception {
        setupCreate();

        String currentDir = this.getResourceDir();
        String blobsDirPath = currentDir + File.separator + BLOBS_DIR + File.separator + KNOWN_IMAGE_FILENAME;
        File file = new File(blobsDirPath);

        // Create the blob
        String blobCsid;
        BlobClient client = new BlobClient();
        try (Response res = createBlob(client, file)) {
            assertStatusCode(res, testName);
            blobCsid = extractId(res);
            if (isBlobCleanup()) {
                allResourceIdsCreated.add(blobCsid);
            }
        }

        //
        // Read the blob back to get the new dimension data
        //
        setupRead();
        BlobsCommon blobsCommon;
        try (Response readResponse = client.read(blobCsid)) {
            assertStatusCode(readResponse, testName);
            blobsCommon = extractCommonPartValue(readResponse);
        }
        Assert.assertNotNull(blobsCommon);

        Assert.assertEquals(blobsCommon.getLength(), KNOWN_IMAGE_SIZE,
                            "The known image blob was not the expected size of " + KNOWN_IMAGE_SIZE);

        MeasuredPartGroup measuredImagePart = blobsCommon.getMeasuredPartGroupList().getMeasuredPartGroup().get(0);
        Assert.assertEquals(measuredImagePart.getMeasuredPart(), BlobClient.IMAGE_MEASURED_PART_LABEL,
                            "First measured part of the image blob was not the image itself.");

        List<DimensionSubGroup> dimensionSubGroupList = measuredImagePart.getDimensionSubGroupList().getDimensionSubGroup();
        DimensionSubGroup widthDimension = dimensionSubGroupList.get(WIDTH_DIMENSION_INDEX);
        Assert.assertEquals(widthDimension.getDimension(), BlobClient.IMAGE_WIDTH_LABEL,
                            "First dimension item of the image blob was not the width.");
        Assert.assertTrue(widthDimension.getValue().compareTo(KNOWN_IMAGE_WIDTH) == 0);

        DimensionSubGroup heightDimension = dimensionSubGroupList.get(HEIGHT_DIMENSION_INDEX);
        Assert.assertEquals(heightDimension.getDimension(), BlobClient.IMAGE_HEIGHT_LABEL,
                            "Second dimension item of the image blob was not the height.");
        Assert.assertTrue(heightDimension.getValue().compareTo(KNOWN_IMAGE_HEIGHT) == 0);
    }

    @Test(dataProvider = "testName", dataProviderClass = AbstractServiceTestImpl.class,
          dependsOnMethods = {"CRUDTests"})
    public void createBlobWithURL(String testName) throws Exception {
        createBlobWithUri(testName, StaticImage.BIRD.getUrl());
        createBlobWithUri(testName, StaticImage.DECK.getUrl());
    }

    @Test(dataProvider = "testName", dataProviderClass = AbstractServiceTestImpl.class,
          dependsOnMethods = {"CRUDTests"})
    public void createBlobWithPost(String testName) throws Exception {
        setupCreate();
        BlobClient client = new BlobClient();

        // iterate over our test files in ../src/test/resources/blobs and create each
        String currentDir = this.getResourceDir();
        String blobsDirPath = currentDir + File.separator + BLOBS_DIR;
        File blobsDir = new File(blobsDirPath);
        if (blobsDir.exists()) {
            File[] children = blobsDir.listFiles();
            if (children != null && children.length > 0) {
                for (File child : children) {
                    try (Response response = createBlob(client, child)) {
                        assertStatusCode(response, testName);
                        if (isBlobCleanup()) {
                            allResourceIdsCreated.add(extractId(response));
                        }
                    }
                }
            } else {
                logger.debug("Directory: {} is empty or cannot be read.", blobsDirPath);
            }
        } else {
            logger.debug("Directory: {} is missing or cannot be read.", blobsDirPath);
        }
    }

    // ---------------------------------------------------------------
    // Utility methods used by tests above
    // ---------------------------------------------------------------

    @Override
    protected PoxPayloadOut createInstance(String identifier) throws Exception {
    	return createBlobInstance(identifier);
    }

    private PoxPayloadOut createBlobInstance(String exitNumber) throws Exception {
    	BlobClient client = new BlobClient();
        String identifier = "blobNumber-" + exitNumber;
        BlobsCommon blob = new BlobsCommon();
        blob.setName(identifier);
        PoxPayloadOut multipart = new PoxPayloadOut(BlobClient.SERVICE_PAYLOAD_NAME);
        PayloadOutputPart commonPart = multipart.addPart(client.getCommonPartName(), blob);

        logger.debug("to be created, blob common");
        logger.debug(objectAsXmlString(blob, BlobsCommon.class));

        return multipart;
    }

	@Override
	protected PoxPayloadOut createInstance(String commonPartName,
			String identifier) throws Exception {
		return createInstance(identifier);
	}

    /*
     * For convenience and terseness, this test method is the base of the test execution dependency chain.  Other test methods may
     * refer to this method in their @Test annotation declarations.
     */
    @Override
    @Test(dataProvider = "testName",
    		dependsOnMethods = {
        		"org.collectionspace.services.client.test.AbstractServiceTestImpl.baseCRUDTests"})
    public void CRUDTests(String testName) {
    	// Do nothing.  Simply here to for a TestNG execution order for our tests
    }

	@Override
	protected BlobsCommon updateInstance(BlobsCommon blobsCommon) {
		BlobsCommon result = new BlobsCommon();

        result.setName("updated-" + blobsCommon.getName());

		return result;
	}

	@Override
	protected void compareUpdatedInstances(BlobsCommon original,
			BlobsCommon updated) throws Exception {
		Assert.assertEquals(updated.getName(), original.getName());
	}
}
