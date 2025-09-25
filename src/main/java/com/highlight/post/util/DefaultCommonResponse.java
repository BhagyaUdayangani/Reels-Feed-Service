package com.highlight.post.util;

import com.highlight.post.entity.response.CommonResponse;
import com.highlight.post.entity.response.MetaData;
import com.highlight.post.enums.CommonMessages;
import com.highlight.post.enums.StatusType;
import reactor.core.publisher.Mono;

import java.util.ArrayList;


//@NOTE this class helps to give response use for reduce redundancy code
public class DefaultCommonResponse {

    public static Mono<CommonResponse> dataIsSaved(CommonResponse commonResponse, String msg, Object savedObject){
        commonResponse.setMeta(new MetaData(false, CommonMessages.REQUEST_SUCCESS,200,msg+" "+"is saved successfully"));
        commonResponse.setData(savedObject);
        commonResponse.setStatus(StatusType.STATUS_SUCCESS);
        return  Mono.just(commonResponse);
    }

    public static Mono<CommonResponse> errorOccurredMsg(CommonResponse commonResponse, String msg, Object dataObject){
        commonResponse.setMeta(new MetaData(true, CommonMessages.INTERNAL_SERVER_ERROR,500, msg));
        commonResponse.setData(dataObject);
        commonResponse.setStatus(StatusType.STATUS_FAIL);
        return Mono.just(commonResponse);
    }

    public static Mono<CommonResponse> dataIsNotAvailable(CommonResponse commonResponse, String msg,String dataObject){
        return errorOccurredMsg(commonResponse, msg, dataObject);
    }

    public static Mono<CommonResponse> retrievedSuccess(CommonResponse commonResponse,Object dataObject){
        commonResponse.setMeta(new MetaData(false, CommonMessages.REQUEST_SUCCESS,200,"reel is retrieved successfully"));
        commonResponse.setData(dataObject);
        commonResponse.setStatus(StatusType.STATUS_SUCCESS);
        return  Mono.just(commonResponse);
    }

    public static Mono<CommonResponse> paginationFailed(CommonResponse commonResponse){
        commonResponse.setMeta(new MetaData(true, CommonMessages.REQUEST_FAIL,500,"pagination issue"));
        commonResponse.setData(new ArrayList<>());
        commonResponse.setStatus(StatusType.STATUS_FAIL);
        return  Mono.just(commonResponse);
    }


    public static Mono<CommonResponse> deleteSuccessfully(CommonResponse commonResponse,Object data){
        commonResponse.setMeta(new MetaData(false, CommonMessages.REQUEST_SUCCESS,200,"reel is deleted successfully"));
        commonResponse.setData(data);
        commonResponse.setStatus(StatusType.STATUS_SUCCESS);
        return  Mono.just(commonResponse);
    }

    public static Mono<CommonResponse> saveSuccessfulMsg(CommonResponse commonResponse, String msg, Object dataObject){
        return retrieveData(commonResponse, dataObject, msg);
    }

    public static Mono<CommonResponse> retrieveData(CommonResponse commonResponse,Object dataObject, String msg){
        commonResponse.setMeta(new MetaData(false, CommonMessages.REQUEST_SUCCESS,200,msg));
        commonResponse.setData(dataObject);
        commonResponse.setStatus(StatusType.STATUS_SUCCESS);
        return  Mono.just(commonResponse);
    }

}
