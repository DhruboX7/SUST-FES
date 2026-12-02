/**
 * Copyright 2018 Google Inc. All Rights Reserved.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

// If the loader is already loaded, just stop.
if (!self.define) {
  let registry = {};

  // Used for `eval` and `importScripts` where we can't get script URL by other means.
  // In both cases, it's safe to use a global var because those functions are synchronous.
  let nextDefineUri;

  const singleRequire = (uri, parentUri) => {
    uri = new URL(uri + ".js", parentUri).href;
    return registry[uri] || (
      
        new Promise(resolve => {
          if ("document" in self) {
            const script = document.createElement("script");
            script.src = uri;
            script.onload = resolve;
            document.head.appendChild(script);
          } else {
            nextDefineUri = uri;
            importScripts(uri);
            resolve();
          }
        })
      
      .then(() => {
        let promise = registry[uri];
        if (!promise) {
          throw new Error(`Module ${uri} didn’t register its module`);
        }
        return promise;
      })
    );
  };

  self.define = (depsNames, factory) => {
    const uri = nextDefineUri || ("document" in self ? document.currentScript.src : "") || location.href;
    if (registry[uri]) {
      // Module is already loading or loaded.
      return;
    }
    let exports = {};
    const require = depUri => singleRequire(depUri, uri);
    const specialDeps = {
      module: { uri },
      exports,
      require
    };
    registry[uri] = Promise.all(depsNames.map(
      depName => specialDeps[depName] || require(depName)
    )).then(deps => {
      factory(...deps);
      return exports;
    });
  };
}
define(['./workbox-43e44e5a'], (function (workbox) { 'use strict';

  self.skipWaiting();
  workbox.clientsClaim();
  /**
   * The precacheAndRoute() method efficiently caches and responds to
   * requests for URLs in the manifest.
   * See https://goo.gl/S9QRab
   */
  workbox.precacheAndRoute([{
    "url": "registerSW.js",
    "revision": "402b66900e731ca748771b6fc5e7a068"
  }, {
    "url": "pwa-maskable-512x512.png",
    "revision": "a14f84929385527653845b6b37d402c1"
  }, {
    "url": "pwa-512x512.png",
    "revision": "2240c49e7fe721a1a21666bf48a7c632"
  }, {
    "url": "pwa-192x192.png",
    "revision": "a632798cc050156dbd4add1bf73bcbdc"
  }, {
    "url": "index.html",
    "revision": "50f8f0cb259f9f4de183a2c2d446f985"
  }, {
    "url": "favicon.ico",
    "revision": "a2ea71f6d89cac7fed62556ee825a6ff"
  }, {
    "url": "favicon-32x32.png",
    "revision": "a511da92692d974534095f1c1b1b166a"
  }, {
    "url": "favicon-16x16.png",
    "revision": "0c30cb0f8626dc7de03424827588ce78"
  }, {
    "url": "apple-touch-icon.png",
    "revision": "d55182ff242e2c0cdc29547a821bfe3a"
  }, {
    "url": "404.html",
    "revision": "fc12eb726ba8a39490abe5b0e65904ab"
  }, {
    "url": "data/theses.json",
    "revision": "ea2b371d6bf48845df58e60790876b6a"
  }, {
    "url": "data/student_photos.json",
    "revision": "f23c129188f628523f9f5bfe64c2f5f9"
  }, {
    "url": "data/species.json",
    "revision": "c823c197b0d02faffe9fca3cc990d3a9"
  }, {
    "url": "data/routine.json",
    "revision": "a6e3b2a6251160519ba4305d7916eece"
  }, {
    "url": "data/resources.sample.json",
    "revision": "3b4597646bf9b650aa7c0bf8e2e38841"
  }, {
    "url": "data/resources.json",
    "revision": "58e0494c51d30eb3494f7c9198986bb9"
  }, {
    "url": "data/notices.json",
    "revision": "e9cd3ffa44093b9f6bd73628283e2fff"
  }, {
    "url": "data/gallery.json",
    "revision": "468c2138531cbe4d22d42525c921d430"
  }, {
    "url": "data/flora_bangladesh_photos.json",
    "revision": "ee47462afc3b785b652d61f4d33eabed"
  }, {
    "url": "data/ecosystems_photos.json",
    "revision": "692b077be8036d9eba1390fdfa9ccec4"
  }, {
    "url": "assets/zoom-in-CnGCDjPK.js",
    "revision": null
  }, {
    "url": "assets/user-qkYsWmuO.js",
    "revision": null
  }, {
    "url": "assets/user-check-CFRubxuN.js",
    "revision": null
  }, {
    "url": "assets/usePageMeta-RPxxHe_1.js",
    "revision": null
  }, {
    "url": "assets/upload-yV6lzcW-.js",
    "revision": null
  }, {
    "url": "assets/trending-up-CgPbDwK5.js",
    "revision": null
  }, {
    "url": "assets/trending-down-CUsT8yV5.js",
    "revision": null
  }, {
    "url": "assets/tree-pine-kb51SzdE.js",
    "revision": null
  }, {
    "url": "assets/trash-2-BgqYJ5Y8.js",
    "revision": null
  }, {
    "url": "assets/tag-DAasmzTv.js",
    "revision": null
  }, {
    "url": "assets/star-qwiG2WwS.js",
    "revision": null
  }, {
    "url": "assets/square-CWUYQBzU.js",
    "revision": null
  }, {
    "url": "assets/search-Dy8xlu6E.js",
    "revision": null
  }, {
    "url": "assets/rolldown-runtime-WkwZ5CU-.js",
    "revision": null
  }, {
    "url": "assets/purify.es-BQJV6A36.js",
    "revision": null
  }, {
    "url": "assets/plus-DkuI4kLI.js",
    "revision": null
  }, {
    "url": "assets/pen-line-BPwRts3l.js",
    "revision": null
  }, {
    "url": "assets/map-pin-BZOaEipC.js",
    "revision": null
  }, {
    "url": "assets/lock-DtK7Ia3p.js",
    "revision": null
  }, {
    "url": "assets/loader-circle-54rXygQZ.js",
    "revision": null
  }, {
    "url": "assets/link-2-5Y1szkeL.js",
    "revision": null
  }, {
    "url": "assets/layers-BMPva10B.js",
    "revision": null
  }, {
    "url": "assets/index.es-CU0IjKjU.js",
    "revision": null
  }, {
    "url": "assets/index-BPgzgyYI.js",
    "revision": null
  }, {
    "url": "assets/index-56G2Uw6l.css",
    "revision": null
  }, {
    "url": "assets/imageUtils-36esVfNT.js",
    "revision": null
  }, {
    "url": "assets/image-qZeZoYLu.js",
    "revision": null
  }, {
    "url": "assets/html2canvas-zRALU_B7.js",
    "revision": null
  }, {
    "url": "assets/hero_forestry_sust.webp",
    "revision": null
  }, {
    "url": "assets/hero_forestry_sust-CkaDMnVE.webp",
    "revision": null
  }, {
    "url": "assets/hero_forestry_sust-CIgbRr-x.js",
    "revision": null
  }, {
    "url": "assets/globe-BgjZwl9Y.js",
    "revision": null
  }, {
    "url": "assets/file-check-L0EBUXdE.js",
    "revision": null
  }, {
    "url": "assets/facultyData-D1UUCQNn.js",
    "revision": null
  }, {
    "url": "assets/eye-CeX2IlyH.js",
    "revision": null
  }, {
    "url": "assets/download-DKZeH_L2.js",
    "revision": null
  }, {
    "url": "assets/createLucideIcon-Cb5vf5t4.js",
    "revision": null
  }, {
    "url": "assets/copy-C8Ou-EaN.js",
    "revision": null
  }, {
    "url": "assets/config-DL_ZdfjX.js",
    "revision": null
  }, {
    "url": "assets/clock-CV_PXTg-.js",
    "revision": null
  }, {
    "url": "assets/circle-x-KHMn3xVh.js",
    "revision": null
  }, {
    "url": "assets/circle-alert-CDMmKJul.js",
    "revision": null
  }, {
    "url": "assets/chevron-up-YEmOTXXN.js",
    "revision": null
  }, {
    "url": "assets/calendar-Chd24nPc.js",
    "revision": null
  }, {
    "url": "assets/book-open-DVOzxD-v.js",
    "revision": null
  }, {
    "url": "assets/award-CrBKf8o_.js",
    "revision": null
  }, {
    "url": "assets/arrow-left-DsGePT1M.js",
    "revision": null
  }, {
    "url": "assets/ThesisArchiveView-D0w6iKph.js",
    "revision": null
  }, {
    "url": "assets/SyllabusView-CkwPsWAx.js",
    "revision": null
  }, {
    "url": "assets/SyllabusProgressTracker-DeVcYIgj.js",
    "revision": null
  }, {
    "url": "assets/SubmitStudentPhotoModal-BMHAmHwQ.js",
    "revision": null
  }, {
    "url": "assets/SpeciesDatabaseView-D9blb-qb.js",
    "revision": null
  }, {
    "url": "assets/ResourceCard-DvIu6-VM.js",
    "revision": null
  }, {
    "url": "assets/PlantIdentifyView-BKLhWanp.js",
    "revision": null
  }, {
    "url": "assets/NoticesView-C7y-TecP.js",
    "revision": null
  }, {
    "url": "assets/NotFoundView-C6zWjnRL.js",
    "revision": null
  }, {
    "url": "assets/FieldGalleryView-FzM1oRNX.js",
    "revision": null
  }, {
    "url": "assets/FacultyDirectoryView-BaaHshZ7.js",
    "revision": null
  }, {
    "url": "assets/ExamBankView-DmaJfsDa.js",
    "revision": null
  }, {
    "url": "assets/DocumentViewerModal-w2wnLM-P.js",
    "revision": null
  }, {
    "url": "assets/DatedRoutineCalendar-BfcnjtPX.js",
    "revision": null
  }, {
    "url": "assets/CoverpageGeneratorView-gp0nmrOW.js",
    "revision": null
  }, {
    "url": "assets/CoursePageView-CKo9XfJS.js",
    "revision": null
  }, {
    "url": "assets/ContributionView-CtSmTAOx.js",
    "revision": null
  }, {
    "url": "assets/CgpaCalculatorView-BQseDuse.js",
    "revision": null
  }, {
    "url": "assets/CatalogView-Z68OHdEo.js",
    "revision": null
  }, {
    "url": "assets/BookmarksView-D9vRgroU.js",
    "revision": null
  }, {
    "url": "assets/BatchFundView-BjVhUPO2.js",
    "revision": null
  }, {
    "url": "assets/AdminView-hQuXYV7-.js",
    "revision": null
  }, {
    "url": "assets/AdminThesesPanel-BEBHAfJU.js",
    "revision": null
  }, {
    "url": "assets/AdminStudentPhotosPanel-icxcg32M.js",
    "revision": null
  }, {
    "url": "assets/AdminSpeciesPanel-IaB23ECo.js",
    "revision": null
  }, {
    "url": "assets/AdminRoutinePanel-CmypZ7jY.js",
    "revision": null
  }, {
    "url": "assets/AdminReviewQueuePanel-4xzj2rZ5.js",
    "revision": null
  }, {
    "url": "assets/AdminNoticesPanel-Dn1vqzx7.js",
    "revision": null
  }, {
    "url": "assets/AdminModal-D0E4jSb9.js",
    "revision": null
  }, {
    "url": "assets/AdminMasterBackupPanel-DrHtQbpm.js",
    "revision": null
  }, {
    "url": "assets/AdminLinksPanel-CFYMiqGf.js",
    "revision": null
  }, {
    "url": "assets/AdminGalleryPanel-C3GJjK6w.js",
    "revision": null
  }, {
    "url": "assets/AdminExamBankPanel-Kt7EgUiE.js",
    "revision": null
  }, {
    "url": "assets/AdminBatchFundPanel-fE7wbPjg.js",
    "revision": null
  }, {
    "url": "assets/AboutView-DUOHNjUm.js",
    "revision": null
  }, {
    "url": "assets/faculty/fac-9.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-8.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-7.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-6.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-5.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-4.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-3.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-25.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-24.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-23.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-22.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-21.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-20.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-2.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-19.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-18.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-17.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-16.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-15.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-14.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-13.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-12.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-11.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-10.webp",
    "revision": null
  }, {
    "url": "assets/faculty/fac-1.webp",
    "revision": null
  }, {
    "url": "assets/aistudio/shahjalal-university-of-science-and-technology-logo-png_seeklogo-344200_2ed07cf2.png",
    "revision": null
  }, {
    "url": "assets/aistudio/image_3be1d6a8.png",
    "revision": null
  }, {
    "url": "apple-touch-icon.png",
    "revision": "d55182ff242e2c0cdc29547a821bfe3a"
  }, {
    "url": "favicon-16x16.png",
    "revision": "0c30cb0f8626dc7de03424827588ce78"
  }, {
    "url": "favicon-32x32.png",
    "revision": "a511da92692d974534095f1c1b1b166a"
  }, {
    "url": "favicon.ico",
    "revision": "a2ea71f6d89cac7fed62556ee825a6ff"
  }, {
    "url": "pwa-192x192.png",
    "revision": "a632798cc050156dbd4add1bf73bcbdc"
  }, {
    "url": "pwa-512x512.png",
    "revision": "2240c49e7fe721a1a21666bf48a7c632"
  }, {
    "url": "pwa-maskable-512x512.png",
    "revision": "a14f84929385527653845b6b37d402c1"
  }, {
    "url": "manifest.webmanifest",
    "revision": "7723a3f760d4e7e8cd0c448d14b6f314"
  }], {});
  workbox.cleanupOutdatedCaches();
  workbox.registerRoute(new workbox.NavigationRoute(workbox.createHandlerBoundToURL("index.html"), {
    denylist: [/^\/api\//]
  }));
  workbox.registerRoute(/\/api\/.*/i, new workbox.NetworkOnly(), 'GET');
  workbox.registerRoute(/^https:\/\/fonts\.googleapis\.com\/.*/i, new workbox.CacheFirst({
    "cacheName": "google-fonts-cache",
    plugins: [new workbox.ExpirationPlugin({
      maxEntries: 10,
      maxAgeSeconds: 31536000
    }), new workbox.CacheableResponsePlugin({
      statuses: [0, 200]
    })]
  }), 'GET');
  workbox.registerRoute(/^https:\/\/fonts\.gstatic\.com\/.*/i, new workbox.CacheFirst({
    "cacheName": "gstatic-fonts-cache",
    plugins: [new workbox.ExpirationPlugin({
      maxEntries: 10,
      maxAgeSeconds: 31536000
    }), new workbox.CacheableResponsePlugin({
      statuses: [0, 200]
    })]
  }), 'GET');

}));
