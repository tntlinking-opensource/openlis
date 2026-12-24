# Collector Results API

## Receive results and images

`POST /api/collector/results`

```json
{
  "eventId": "a31430955ad74944a01d00c6b2c7a26c",
  "instrumentMatchCode": "EH8500",
  "instrumentName": "EH-8500",
  "sampleNo": "2",
  "patientName": "郭白秋",
  "patientSex": "女",
  "testTime": "2026-09-17T17:46:30",
  "protocol": "HL7",
  "results": [
    {
      "channelCode": "6690-2",
      "channelName": "WBC",
      "value": "4.89",
      "unit": "10*9/L",
      "abnormalFlag": "N",
      "referenceRange": "3.50-9.50"
    }
  ],
  "images": [
    {
      "channelCode": "12003",
      "channelName": "WBC Histogram. BMP",
      "imageType": "Image",
      "format": "PNG",
      "contentType": "image/png",
      "base64Data": "iVBORw0KGgo..."
    }
  ]
}
```

`instrumentMatchCode` is the unique instrument match code configured in instrument management. The server resolves the instrument by this code. `sbDjid` is optional and kept only for compatibility with older collectors.

The endpoint is idempotent by `eventId`. Re-sending the same event does not create duplicate raw results or images.

When `testTime` is supplied by the instrument, it is used for the raw record, sample inspection date, and collector event log. If it is absent, the server uses the current time.

## Image metadata

`GET /api/collector/results/{eventId}/images`

Returns image IDs, channel information, content type, and image size.

## Image content

`GET /api/collector/images/{imageId}`

Returns the decoded image bytes with the stored content type, for example `image/png`.

## Health check

`GET /api/collector/health`
